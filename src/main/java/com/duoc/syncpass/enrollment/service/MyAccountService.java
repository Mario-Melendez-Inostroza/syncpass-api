package com.duoc.syncpass.enrollment.service;

import com.duoc.syncpass.exception.ConflictException;
import com.duoc.syncpass.exception.RecordNotFoundException;
import com.duoc.syncpass.enrollment.dto.MyProfileDto;
import com.duoc.syncpass.enrollment.dto.WorkshopDto;
import com.duoc.syncpass.model.Attendee;
import com.duoc.syncpass.model.Event;
import com.duoc.syncpass.model.Enrollment;
import com.duoc.syncpass.model.enums.EnrollmentStatus;
import com.duoc.syncpass.model.enums.ParticipantType;
import com.duoc.syncpass.repository.AttendeeRepository;
import com.duoc.syncpass.repository.EventRepository;
import com.duoc.syncpass.repository.EnrollmentRepository;
import com.duoc.syncpass.service.AuthService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * La cuenta del Asistente / Beneficiario Comunitario (caso §3.1): registrarse, ver los talleres e inscribirse.
 * Sin datos personales en la base: el asistente es un código sintético vinculado al sub de Cognito (caso §5.1).
 */
@Service
public class MyAccountService {

    static final String PREFIJO_CODIGO = "REG-";
    /** Un taller sigue apareciendo unas horas después de su inicio (por si empezó tarde). */
    static final Duration GRACIA = Duration.ofHours(6);

    private final AuthService authService;
    private final AttendeeRepository asistentes;
    private final EventRepository eventos;
    private final EnrollmentRepository inscripciones;

    public MyAccountService(AuthService authService, AttendeeRepository asistentes, EventRepository eventos,
                           EnrollmentRepository inscripciones) {
        this.authService = authService;
        this.asistentes = asistentes;
        this.eventos = eventos;
        this.inscripciones = inscripciones;
    }

    /** Crea la cuenta (Cognito, grupo ASISTENTE) y su asistente sintético. Si falla la base, revierte la cuenta. */
    public MyProfileDto registrar(String email, String password, ParticipantType tipo) {
        String sub = authService.crearCuentaEnGrupo(email, password, "Asistente", AuthService.ROL_ASISTENTE);
        try {
            Attendee a = new Attendee();
            a.setCodigo(PREFIJO_CODIGO + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase());
            a.setTipo(tipo);
            a.setEstadoInscripcion(EnrollmentStatus.INSCRITO);
            a.setUsuarioSub(sub);
            return MyProfileDto.de(asistentes.saveAndFlush(a));
        } catch (RuntimeException ex) {
            authService.revertirCuenta(email, sub, ex);
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public MyProfileDto perfil(String sub) {
        return MyProfileDto.de(asistenteDe(sub));
    }

    @Transactional(readOnly = true)
    public List<WorkshopDto> talleres(String sub) {
        Attendee yo = asistenteDe(sub);
        Instant desde = Instant.now().minus(GRACIA);
        Map<Long, Long> inscritosPorEvento = new HashMap<>();
        for (Object[] fila : inscripciones.contarPorEvento()) inscritosPorEvento.put((Long) fila[0], (Long) fila[1]);
        Set<Long> mios = new HashSet<>(inscripciones.eventosDe(yo.getId()));
        return eventos.findAll().stream()
                .filter(e -> !e.getFechaHoraProgramada().isBefore(desde))
                .sorted(Comparator.comparing(Event::getFechaHoraProgramada))
                .map(e -> {
                    long inscritos = inscritosPorEvento.getOrDefault(e.getId(), 0L);
                    Integer libres = e.getCuposMaximos() == null ? null : (int) Math.max(0, e.getCuposMaximos() - inscritos);
                    return new WorkshopDto(e.getId(), e.getNombre(), e.getProyecto().getTitulo(), e.getFechaHoraProgramada(),
                            e.getRecinto(), e.getCuposMaximos(), inscritos, libres, mios.contains(e.getId()));
                })
                .toList();
    }

    @Transactional
    public void inscribir(String sub, Long eventoId) {
        Attendee yo = asistenteDe(sub);
        Event evento = eventos.findById(eventoId)
                .orElseThrow(() -> new RecordNotFoundException("El taller no existe."));
        if (evento.getFechaHoraProgramada().isBefore(Instant.now().minus(GRACIA))) {
            throw new ConflictException("Este taller ya ocurrió.");
        }
        if (inscripciones.existsByAsistenteIdAndEventoId(yo.getId(), eventoId)) {
            throw new ConflictException("Ya estás inscrito en este taller.");
        }
        if (evento.getCuposMaximos() != null && inscripciones.countByEventoId(eventoId) >= evento.getCuposMaximos()) {
            throw new ConflictException("El taller no tiene cupos disponibles.");
        }
        Enrollment i = new Enrollment();
        i.setAsistente(yo);
        i.setEvento(evento);
        try {
            inscripciones.saveAndFlush(i);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Ya estás inscrito en este taller.");
        }
    }

    /** Idempotente: si no estaba inscrito, no pasa nada. */
    @Transactional
    public void cancelar(String sub, Long eventoId) {
        Attendee yo = asistenteDe(sub);
        inscripciones.findByAsistenteIdAndEventoId(yo.getId(), eventoId).ifPresent(inscripciones::delete);
    }

    private Attendee asistenteDe(String sub) {
        return asistentes.findByUsuarioSub(sub)
                .orElseThrow(() -> new RecordNotFoundException("Tu cuenta no tiene un perfil de asistente."));
    }
}
