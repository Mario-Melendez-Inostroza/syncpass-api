package com.duoc.syncpass.attendee.controller;

import com.duoc.syncpass.attendee.dto.AttendeeCreateRequest;
import com.duoc.syncpass.attendee.dto.AttendeeUpdateRequest;
import com.duoc.syncpass.attendee.dto.AttendeeRowDto;
import com.duoc.syncpass.attendee.service.AttendeeService;
import com.duoc.syncpass.common.dto.ApiResponse;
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

/** Gestión de asistentes por el Docente / Coordinador(a). El acceso por rol (COORDINADOR) se declara en SecurityConfig. */
@RestController
@RequestMapping("/api/asistentes")
public class AttendeeController {

    private final AttendeeService asistenteService;

    public AttendeeController(AttendeeService asistenteService) {
        this.asistenteService = asistenteService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AttendeeRowDto>>> listar() {
        return ResponseEntity.ok(ApiResponse.ok(asistenteService.listar(), "Asistentes"));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<List<AttendeeRowDto>>> crear(@Valid @RequestBody AttendeeCreateRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(asistenteService.crear(req), "Asistentes creados"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<AttendeeRowDto>> actualizar(@PathVariable("id") Long id,
                                                                    @Valid @RequestBody AttendeeUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(asistenteService.actualizar(id, req), "Asistente actualizado"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> eliminar(@PathVariable("id") Long id) {
        asistenteService.eliminar(id);
        return ResponseEntity.ok(ApiResponse.ok(null, "Asistente eliminado"));
    }
}
