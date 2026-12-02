package com.duoc.syncpass.report.service;

import com.duoc.syncpass.exception.RecordNotFoundException;
import com.duoc.syncpass.report.dto.ReportDtos.EventReport;
import com.duoc.syncpass.report.dto.ReportDtos.ReportResponse;
import com.duoc.syncpass.report.dto.ReportDtos.ProjectReport;
import com.duoc.syncpass.report.dto.ReportDtos.Totals;
import com.duoc.syncpass.model.Event;
import com.duoc.syncpass.model.Project;
import com.duoc.syncpass.repository.AttendanceRepository;
import com.duoc.syncpass.repository.SurveyRepository;
import com.duoc.syncpass.repository.EventRepository;
import com.duoc.syncpass.repository.ProjectRepository;
import com.duoc.syncpass.sync.dto.CommentDto;
import com.duoc.syncpass.sync.dto.ProjectDto;
import com.duoc.syncpass.sync.dto.EventSummaryResponse;
import com.duoc.syncpass.sync.service.SyncService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/**
 * Informe de impacto consolidado por proyecto y general (caso §2.2 punto 4 y §2.4: "automatizando la generación de
 * reportes e informes de impacto institucionales"). Se calcula al pedirlo, con lo que los teléfonos ya sincronizaron.
 */
@Service
public class ReportService {

    /** Cuántos comentarios por evento entran al informe (los más recientes). */
    static final int MAX_COMENTARIOS_POR_EVENTO = 100;

    private final ProjectRepository proyectoRepository;
    private final EventRepository eventoRepository;
    private final AttendanceRepository asistenciaRepository;
    private final SurveyRepository encuestaRepository;
    private final SyncService syncService;

    public ReportService(ProjectRepository proyectoRepository,
                          EventRepository eventoRepository,
                          AttendanceRepository asistenciaRepository,
                          SurveyRepository encuestaRepository,
                          SyncService syncService) {
        this.proyectoRepository = proyectoRepository;
        this.eventoRepository = eventoRepository;
        this.asistenciaRepository = asistenciaRepository;
        this.encuestaRepository = encuestaRepository;
        this.syncService = syncService;
    }

    /** @param proyectoId un proyecto concreto, o null para todos. */
    @Transactional(readOnly = true)
    public ReportResponse generar(Long proyectoId) {
        List<Project> proyectos;
        if (proyectoId == null) {
            proyectos = proyectoRepository.findAll().stream()
                    .sorted(Comparator.comparing(Project::getTitulo, String.CASE_INSENSITIVE_ORDER)).toList();
        } else {
            proyectos = List.of(proyectoRepository.findById(proyectoId)
                    .orElseThrow(() -> new RecordNotFoundException("El proyecto no existe")));
        }

        List<ProjectReport> informes = proyectos.stream().map(this::deProyecto).toList();
        List<EventReport> todosLosEventos = informes.stream().flatMap(p -> p.eventos().stream()).toList();
        // Una persona puede asistir a eventos de proyectos distintos: con varios proyectos hay que contarla una sola vez.
        long unicos = informes.size() == 1
                ? informes.get(0).totales().asistentesUnicos()
                : (proyectoId == null ? asistenciaRepository.asistentesUnicosGeneral() : 0);
        return new ReportResponse(Instant.now(), informes, totalizar(todosLosEventos, unicos));
    }

    private ProjectReport deProyecto(Project p) {
        List<Event> eventos = eventoRepository.findByProyectoIdOrderByFechaHoraProgramadaAsc(p.getId());
        List<EventReport> filas = eventos.stream().map(this::deEvento).toList();
        long unicos = asistenciaRepository.asistentesUnicosDeProyecto(p.getId());
        return new ProjectReport(ProjectDto.de(p), filas, totalizar(filas, unicos));
    }

    private EventReport deEvento(Event e) {
        EventSummaryResponse r = syncService.resumen(e.getId());
        List<CommentDto> comentarios =
                encuestaRepository.comentariosPorEvento(e.getId(), Pageable.ofSize(MAX_COMENTARIOS_POR_EVENTO));
        return new EventReport(e.getId(), e.getNombre(), e.getFechaHoraProgramada(), e.getCuposMaximos(),
                r.quorumMinimo(), r.quorumCumplido(), r.totalMarcados(), r.validas(), r.fueraDeRadio(), r.sinUbicacion(),
                r.encuestasRecibidas(), tasa(r.encuestasRecibidas(), r.totalMarcados()),
                r.satisfaccionPromedio(), r.utilidadPromedio(), comentarios);
    }

    private static Totals totalizar(List<EventReport> eventos, long asistentesUnicos) {
        long marcados = eventos.stream().mapToLong(EventReport::totalMarcados).sum();
        long encuestas = eventos.stream().mapToLong(EventReport::encuestasRecibidas).sum();
        int conMinimo = (int) eventos.stream().filter(e -> e.quorumMinimo() != null).count();
        int cumplidos = (int) eventos.stream().filter(e -> Boolean.TRUE.equals(e.quorumCumplido())).count();
        return new Totals(eventos.size(), conMinimo, cumplidos, marcados, asistentesUnicos, encuestas,
                tasa(encuestas, marcados), promedioPonderado(eventos, true), promedioPonderado(eventos, false));
    }

    /** Promedio global ponderado por la cantidad de encuestas de cada evento (no un promedio de promedios). */
    private static Double promedioPonderado(List<EventReport> eventos, boolean satisfaccion) {
        double suma = 0;
        long n = 0;
        for (EventReport e : eventos) {
            Double promedio = satisfaccion ? e.satisfaccionPromedio() : e.utilidadPromedio();
            if (promedio != null && e.encuestasRecibidas() > 0) {
                suma += promedio * e.encuestasRecibidas();
                n += e.encuestasRecibidas();
            }
        }
        return n == 0 ? null : Math.round(suma / n * 100.0) / 100.0;
    }

    private static Double tasa(long encuestas, long marcados) {
        return marcados == 0 ? null : Math.round((double) encuestas / marcados * 1000.0) / 1000.0;
    }
}
