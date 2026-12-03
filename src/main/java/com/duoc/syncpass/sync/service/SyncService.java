package com.duoc.syncpass.sync.service;

import com.duoc.syncpass.exception.RecordNotFoundException;
import com.duoc.syncpass.model.Attendance;
import com.duoc.syncpass.model.Attendee;
import com.duoc.syncpass.model.Survey;
import com.duoc.syncpass.model.Event;
import com.duoc.syncpass.model.enums.ValidationStatus;
import com.duoc.syncpass.repository.AttendanceRepository;
import com.duoc.syncpass.repository.AttendeeRepository;
import com.duoc.syncpass.repository.SurveyRepository;
import com.duoc.syncpass.repository.EventRepository;
import com.duoc.syncpass.repository.ProjectRepository;
import com.duoc.syncpass.sync.dto.AttendanceSyncItem;
import com.duoc.syncpass.sync.dto.AttendeeDto;
import com.duoc.syncpass.sync.dto.CatalogResponse;
import com.duoc.syncpass.sync.dto.SurveySyncItem;
import com.duoc.syncpass.sync.dto.EventDto;
import com.duoc.syncpass.sync.dto.SyncBatchResponse;
import com.duoc.syncpass.sync.dto.SyncReason;
import com.duoc.syncpass.sync.dto.ProjectDto;
import com.duoc.syncpass.sync.dto.SyncResultItem;
import com.duoc.syncpass.sync.dto.EventSummaryResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Sincronización por lotes entre el móvil (offline-first) y el servidor.
 *
 * Reglas que sostienen todo el diseño:
 *  - Cada registro es independiente: uno inválido o duplicado no tumba ni revierte a los demás. Por eso
 *    cada ítem corre en SU PROPIA transacción (TransactionTemplate), no en una transacción del lote.
 *  - Reenviar un lote es inocuo: el uuid generado por el teléfono es la clave de idempotencia.
 *  - ACEPTADO y DUPLICADO significan que el registro ya existe en el servidor.
 *  - El usuario que registra sale del JWT; nunca del cuerpo.
 */
@Service
public class SyncService {

    private static final Logger log = LoggerFactory.getLogger(SyncService.class);

    private static final int UUID_MAX = 36;

    private final ProjectRepository proyectoRepository;
    private final EventRepository eventoRepository;
    private final AttendeeRepository asistenteRepository;
    private final AttendanceRepository asistenciaRepository;
    private final SurveyRepository encuestaRepository;
    private final Validator validator;
    private final TransactionTemplate transaccion;

    public SyncService(ProjectRepository proyectoRepository,
                       EventRepository eventoRepository,
                       AttendeeRepository asistenteRepository,
                       AttendanceRepository asistenciaRepository,
                       SurveyRepository encuestaRepository,
                       Validator validator,
                       PlatformTransactionManager transactionManager) {
        this.proyectoRepository = proyectoRepository;
        this.eventoRepository = eventoRepository;
        this.asistenteRepository = asistenteRepository;
        this.asistenciaRepository = asistenciaRepository;
        this.encuestaRepository = encuestaRepository;
        this.validator = validator;
        this.transaccion = new TransactionTemplate(transactionManager);
    }

    // ------------------------------------------------------------------ catálogo

    /**
     * @param desde si es null devuelve todo; si no, lo modificado desde ese instante (inclusive).
     */
    @Transactional(readOnly = true)
    public CatalogResponse catalogo(Instant desde) {
        // Se toma ANTES de consultar: una fila modificada mientras se arma la respuesta queda con una
        // marca >= servidorEn y vuelve en la próxima sincronización, en vez de perderse.
        Instant servidorEn = Instant.now();

        var proyectos = desde == null ? proyectoRepository.findAll()
                : proyectoRepository.findByActualizadoEnGreaterThanEqual(desde);
        var eventos = desde == null ? eventoRepository.findAll()
                : eventoRepository.findByActualizadoEnGreaterThanEqual(desde);
        var asistentes = desde == null ? asistenteRepository.findAll()
                : asistenteRepository.findByActualizadoEnGreaterThanEqual(desde);

        return new CatalogResponse(servidorEn,
                proyectos.stream().map(ProjectDto::de).toList(),
                eventos.stream().map(EventDto::de).toList(),
                asistentes.stream().map(AttendeeDto::de).toList());
    }

    // ------------------------------------------------------------------ asistencias

    public SyncBatchResponse sincronizarAsistencias(List<AttendanceSyncItem> items, String registradoPorSub) {
        List<SyncResultItem> resultados = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            resultados.add(procesarAsistencia(i, items.get(i), registradoPorSub));
        }
        SyncBatchResponse respuesta = SyncBatchResponse.de(resultados);
        log.info("Lote de asistencias: {} aceptadas, {} duplicadas, {} rechazadas",
                respuesta.aceptados(), respuesta.duplicados(), respuesta.rechazados());
        return respuesta;
    }

    private SyncResultItem procesarAsistencia(int indice, AttendanceSyncItem item, String sub) {
        if (item == null) {
            return SyncResultItem.invalido(indice, null, "registro");
        }
        String camposInvalidos = camposInvalidos(item);
        if (camposInvalidos != null) {
            return SyncResultItem.invalido(indice, uuidSeguro(item.getUuid()), camposInvalidos);
        }

        try {
            return transaccion.execute(status -> guardarAsistencia(indice, item, sub));
        } catch (DataIntegrityViolationException ex) {
            // Otra petición concurrente (p. ej. un reintento que se cruzó) ganó la carrera por la
            // restricción única. Se resuelve releyendo: ya existe, así que es un duplicado.
            return resolverCarreraAsistencia(indice, item, ex);
        }
    }

    private SyncResultItem guardarAsistencia(int indice, AttendanceSyncItem item, String sub) {
        var porUuid = asistenciaRepository.findByUuid(item.getUuid());
        if (porUuid.isPresent()) {
            return SyncResultItem.duplicado(indice, item.getUuid(), SyncReason.UUID_YA_REGISTRADO,
                    porUuid.get().getId());
        }

        Event evento = eventoRepository.findById(item.getEventoId()).orElse(null);
        if (evento == null) {
            return SyncResultItem.rechazado(indice, item.getUuid(), SyncReason.EVENTO_NO_ENCONTRADO);
        }
        Attendee asistente = asistenteRepository.findById(item.getAsistenteId()).orElse(null);
        if (asistente == null) {
            return SyncResultItem.rechazado(indice, item.getUuid(), SyncReason.ASISTENTE_NO_ENCONTRADO);
        }

        var porPareja = asistenciaRepository.findByEventoIdAndAsistenteId(evento.getId(), asistente.getId());
        if (porPareja.isPresent()) {
            return SyncResultItem.duplicado(indice, item.getUuid(), SyncReason.ASISTENTE_YA_MARCADO,
                    porPareja.get().getId());
        }

        Geo.Classification geo = Geo.clasificar(item.getLatitud(), item.getLongitud(), evento);

        Attendance asistencia = new Attendance();
        asistencia.setUuid(item.getUuid());
        asistencia.setEvento(evento);
        asistencia.setAsistente(asistente);
        asistencia.setMarcadoEn(item.getMarcadoEn());
        asistencia.setLatitud(item.getLatitud());
        asistencia.setLongitud(item.getLongitud());
        asistencia.setDistanciaMetros(geo.distanciaMetros());
        asistencia.setEstadoValidacion(geo.estado());
        asistencia.setRegistradoPorSub(sub);
        asistencia.setRecibidoEn(Instant.now());

        // saveAndFlush: la violación de la restricción única debe saltar AQUÍ, dentro de la transacción
        // del ítem, y no al hacer commit, donde ya no habría forma de atribuirla a este registro.
        Attendance guardada = asistenciaRepository.saveAndFlush(asistencia);
        return SyncResultItem.aceptado(indice, item.getUuid(), guardada.getId(),
                geo.estado(), geo.distanciaMetros());
    }

    private SyncResultItem resolverCarreraAsistencia(int indice, AttendanceSyncItem item,
                                                        DataIntegrityViolationException causa) {
        var porUuid = asistenciaRepository.findByUuid(item.getUuid());
        if (porUuid.isPresent()) {
            return SyncResultItem.duplicado(indice, item.getUuid(), SyncReason.UUID_YA_REGISTRADO,
                    porUuid.get().getId());
        }
        var porPareja = asistenciaRepository.findByEventoIdAndAsistenteId(item.getEventoId(), item.getAsistenteId());
        if (porPareja.isPresent()) {
            return SyncResultItem.duplicado(indice, item.getUuid(), SyncReason.ASISTENTE_YA_MARCADO,
                    porPareja.get().getId());
        }
        // Una violación de integridad que no es ninguna de las dos restricciones únicas conocidas.
        log.warn("Integridad violada al guardar una asistencia (indice={}): {}", indice,
                causa.getClass().getSimpleName());
        return SyncResultItem.invalido(indice, item.getUuid(), "integridad");
    }

    // ------------------------------------------------------------------ encuestas

    public SyncBatchResponse sincronizarEncuestas(List<SurveySyncItem> items) {
        List<SyncResultItem> resultados = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            resultados.add(procesarEncuesta(i, items.get(i)));
        }
        SyncBatchResponse respuesta = SyncBatchResponse.de(resultados);
        log.info("Lote de encuestas: {} aceptadas, {} duplicadas, {} rechazadas",
                respuesta.aceptados(), respuesta.duplicados(), respuesta.rechazados());
        return respuesta;
    }

    private SyncResultItem procesarEncuesta(int indice, SurveySyncItem item) {
        if (item == null) {
            return SyncResultItem.invalido(indice, null, "registro");
        }
        String camposInvalidos = camposInvalidos(item);
        if (camposInvalidos != null) {
            return SyncResultItem.invalido(indice, uuidSeguro(item.getUuid()), camposInvalidos);
        }

        try {
            return transaccion.execute(status -> guardarEncuesta(indice, item));
        } catch (DataIntegrityViolationException ex) {
            return resolverCarreraEncuesta(indice, item, ex);
        }
    }

    private SyncResultItem guardarEncuesta(int indice, SurveySyncItem item) {
        var porUuid = encuestaRepository.findByUuid(item.getUuid());
        if (porUuid.isPresent()) {
            return SyncResultItem.duplicado(indice, item.getUuid(), SyncReason.UUID_YA_REGISTRADO,
                    porUuid.get().getId());
        }

        Attendance asistencia = asistenciaRepository.findByUuid(item.getAsistenciaUuid()).orElse(null);
        if (asistencia == null) {
            // Transitorio: la encuesta pudo llegar antes que su asistencia. El cliente la deja PENDIENTE.
            return SyncResultItem.rechazado(indice, item.getUuid(), SyncReason.ASISTENCIA_NO_ENCONTRADA);
        }

        var porAsistencia = encuestaRepository.findByAsistenciaId(asistencia.getId());
        if (porAsistencia.isPresent()) {
            return SyncResultItem.duplicado(indice, item.getUuid(), SyncReason.ENCUESTA_YA_REGISTRADA,
                    porAsistencia.get().getId());
        }

        Survey encuesta = new Survey();
        encuesta.setUuid(item.getUuid());
        encuesta.setAsistencia(asistencia);
        encuesta.setSatisfaccion(item.getSatisfaccion());
        encuesta.setUtilidad(item.getUtilidad());
        encuesta.setComentarios(item.getComentarios());
        encuesta.setEnviadaEn(item.getEnviadaEn());
        encuesta.setRecibidaEn(Instant.now());

        Survey guardada = encuestaRepository.saveAndFlush(encuesta);
        return SyncResultItem.aceptado(indice, item.getUuid(), guardada.getId(), null, null);
    }

    private SyncResultItem resolverCarreraEncuesta(int indice, SurveySyncItem item,
                                                      DataIntegrityViolationException causa) {
        var porUuid = encuestaRepository.findByUuid(item.getUuid());
        if (porUuid.isPresent()) {
            return SyncResultItem.duplicado(indice, item.getUuid(), SyncReason.UUID_YA_REGISTRADO,
                    porUuid.get().getId());
        }
        var asistencia = asistenciaRepository.findByUuid(item.getAsistenciaUuid());
        if (asistencia.isPresent()) {
            var porAsistencia = encuestaRepository.findByAsistenciaId(asistencia.get().getId());
            if (porAsistencia.isPresent()) {
                return SyncResultItem.duplicado(indice, item.getUuid(), SyncReason.ENCUESTA_YA_REGISTRADA,
                        porAsistencia.get().getId());
            }
        }
        log.warn("Integridad violada al guardar una encuesta (indice={}): {}", indice,
                causa.getClass().getSimpleName());
        return SyncResultItem.invalido(indice, item.getUuid(), "integridad");
    }

    // ------------------------------------------------------------------ resumen

    @Transactional(readOnly = true)
    public EventSummaryResponse resumen(Long eventoId) {
        Event evento = eventoRepository.findById(eventoId)
                .orElseThrow(() -> new RecordNotFoundException("El evento no existe"));

        long marcados = asistenciaRepository.countByEventoId(eventoId);
        return new EventSummaryResponse(
                evento.getId(),
                evento.getNombre(),
                evento.getCuposMaximos(),
                evento.getQuorumMinimo(),
                EventSummaryResponse.cumple(evento.getQuorumMinimo(), marcados),
                marcados,
                asistenciaRepository.countByEventoIdAndEstadoValidacion(eventoId, ValidationStatus.VALIDA),
                asistenciaRepository.countByEventoIdAndEstadoValidacion(eventoId, ValidationStatus.FUERA_DE_RADIO),
                asistenciaRepository.countByEventoIdAndEstadoValidacion(eventoId, ValidationStatus.SIN_UBICACION),
                encuestaRepository.contarPorEvento(eventoId),
                redondear(encuestaRepository.promedioSatisfaccion(eventoId)),
                redondear(encuestaRepository.promedioUtilidad(eventoId)),
                asistenciaRepository.primeraMarcacion(eventoId),
                asistenciaRepository.ultimaMarcacion(eventoId));
    }

    // ------------------------------------------------------------------ utilidades

    /** Nombres de los campos inválidos (ordenados, sin valores), o null si el ítem es válido. */
    private <T> String camposInvalidos(T item) {
        Set<ConstraintViolation<T>> violaciones = validator.validate(item);
        if (violaciones.isEmpty()) {
            return null;
        }
        return violaciones.stream()
                .map(v -> v.getPropertyPath().toString())
                .distinct()
                .sorted()
                .collect(Collectors.joining(","));
    }

    /** Devuelve el uuid solo si es razonable, para no reflejar de vuelta una cadena enorme. */
    private static String uuidSeguro(String uuid) {
        return uuid != null && uuid.length() <= UUID_MAX ? uuid : null;
    }

    private static Double redondear(Double valor) {
        return valor == null ? null : Math.round(valor * 100.0) / 100.0;
    }
}
