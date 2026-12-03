package com.duoc.syncpass.event.controller;

import com.duoc.syncpass.common.dto.ApiResponse;
import com.duoc.syncpass.event.dto.EventRequest;
import com.duoc.syncpass.event.service.EventService;
import com.duoc.syncpass.sync.dto.AttendanceRowDto;
import com.duoc.syncpass.sync.dto.CommentDto;
import com.duoc.syncpass.sync.dto.EventDto;
import com.duoc.syncpass.sync.dto.EventSummaryResponse;
import com.duoc.syncpass.sync.service.SyncService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Supervisión y gestión de eventos por el Docente / Coordinador(a): quórum en vivo (caso §2.4 y §4.1), reporte
 * de asistencia y alta, edición y baja de eventos (§3.1). El acceso por rol (COORDINADOR) se declara en
 * SecurityConfig.
 */
@RestController
@RequestMapping("/api/eventos")
public class EventController {

    private final SyncService syncService;
    private final EventService eventoService;

    public EventController(SyncService syncService, EventService eventoService) {
        this.syncService = syncService;
        this.eventoService = eventoService;
    }

    @GetMapping("/{id}/resumen")
    public ResponseEntity<ApiResponse<EventSummaryResponse>> resumen(@PathVariable("id") Long id) {
        return ResponseEntity.ok(ApiResponse.ok(syncService.resumen(id), "Resumen del evento"));
    }

    @GetMapping("/{id}/asistencias")
    public ResponseEntity<ApiResponse<List<AttendanceRowDto>>> asistencias(@PathVariable("id") Long id) {
        return ResponseEntity.ok(ApiResponse.ok(eventoService.asistencias(id), "Asistencias del evento"));
    }

    @GetMapping("/{id}/comentarios")
    public ResponseEntity<ApiResponse<List<CommentDto>>> comentarios(@PathVariable("id") Long id) {
        return ResponseEntity.ok(ApiResponse.ok(eventoService.comentarios(id), "Comentarios del evento"));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<EventDto>> crear(@Valid @RequestBody EventRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(eventoService.crear(req), "Evento creado"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<EventDto>> actualizar(@PathVariable("id") Long id,
                                                             @Valid @RequestBody EventRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(eventoService.actualizar(id, req), "Evento actualizado"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> eliminar(@PathVariable("id") Long id) {
        eventoService.eliminar(id);
        return ResponseEntity.ok(ApiResponse.ok(null, "Evento eliminado"));
    }
}
