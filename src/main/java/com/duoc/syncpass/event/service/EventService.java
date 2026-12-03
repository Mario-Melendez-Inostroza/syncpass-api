package com.duoc.syncpass.event.service;

import com.duoc.syncpass.event.dto.EventRequest;
import com.duoc.syncpass.exception.ConflictException;
import com.duoc.syncpass.exception.RecordNotFoundException;
import com.duoc.syncpass.model.Event;
import com.duoc.syncpass.model.Project;
import com.duoc.syncpass.repository.AttendanceRepository;
import com.duoc.syncpass.repository.SurveyRepository;
import com.duoc.syncpass.repository.EventRepository;
import com.duoc.syncpass.repository.ProjectRepository;
import com.duoc.syncpass.sync.dto.AttendanceRowDto;
import com.duoc.syncpass.sync.dto.CommentDto;
import com.duoc.syncpass.sync.dto.EventDto;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Eventos o talleres que gestiona el Docente / Coordinador(a) (caso §3.1) y su reporte de asistencia. */
@Service
public class EventService {

    /** Tope de comentarios que devuelve un evento: los más recientes. */
    static final int MAX_COMENTARIOS = 200;

    private final EventRepository eventoRepository;
    private final ProjectRepository proyectoRepository;
    private final AttendanceRepository asistenciaRepository;
    private final SurveyRepository encuestaRepository;

    public EventService(EventRepository eventoRepository,
                         ProjectRepository proyectoRepository,
                         AttendanceRepository asistenciaRepository,
                         SurveyRepository encuestaRepository) {
        this.eventoRepository = eventoRepository;
        this.proyectoRepository = proyectoRepository;
        this.asistenciaRepository = asistenciaRepository;
        this.encuestaRepository = encuestaRepository;
    }

    @Transactional
    public EventDto crear(EventRequest req) {
        Event evento = new Event();
        aplicar(evento, req);
        return EventDto.de(eventoRepository.saveAndFlush(evento));
    }

    @Transactional
    public EventDto actualizar(Long id, EventRequest req) {
        Event evento = buscar(id);
        aplicar(evento, req);
        return EventDto.de(eventoRepository.saveAndFlush(evento));
    }

    /**
     * Un evento con asistencias no se elimina: sería perder evidencia de terreno (caso §4.1, cero pérdida de
     * información). Además el catálogo incremental no propaga borrados a los teléfonos ya sincronizados.
     */
    @Transactional
    public void eliminar(Long id) {
        Event evento = buscar(id);
        if (asistenciaRepository.existsByEventoId(id)) {
            throw new ConflictException("El evento ya tiene asistencias registradas y no se puede eliminar");
        }
        eventoRepository.delete(evento);
    }

    @Transactional(readOnly = true)
    public List<AttendanceRowDto> asistencias(Long eventoId) {
        buscar(eventoId);
        return asistenciaRepository.filasPorEvento(eventoId);
    }

    /** Los comentarios de las encuestas del evento (los más recientes primero), sin nada que identifique al asistente. */
    @Transactional(readOnly = true)
    public List<CommentDto> comentarios(Long eventoId) {
        buscar(eventoId);
        return encuestaRepository.comentariosPorEvento(eventoId, Pageable.ofSize(MAX_COMENTARIOS));
    }

    private Event buscar(Long id) {
        return eventoRepository.findById(id)
                .orElseThrow(() -> new RecordNotFoundException("El evento no existe"));
    }

    private void aplicar(Event e, EventRequest req) {
        Project proyecto = proyectoRepository.findById(req.getProyectoId())
                .orElseThrow(() -> new RecordNotFoundException("El proyecto no existe"));
        e.setProyecto(proyecto);
        e.setNombre(req.getNombre().trim());
        e.setFechaHoraProgramada(req.getFechaHoraProgramada());
        e.setCuposMaximos(req.getCuposMaximos());
        e.setQuorumMinimo(req.getQuorumMinimo());
        e.setRecinto(req.getRecinto());
        e.setLatitud(req.getLatitud());
        e.setLongitud(req.getLongitud());
        e.setRadioMetros(req.getRadioMetros() != null ? req.getRadioMetros() : Event.RADIO_POR_DEFECTO_METROS);
    }
}
