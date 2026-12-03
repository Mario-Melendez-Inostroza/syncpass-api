package com.duoc.syncpass.project.controller;

import com.duoc.syncpass.common.dto.ApiResponse;
import com.duoc.syncpass.project.dto.ProjectRequest;
import com.duoc.syncpass.project.service.ProjectService;
import com.duoc.syncpass.sync.dto.ProjectDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Gestión de proyectos por el Docente / Coordinador(a) (caso §3.1). El acceso por rol (COORDINADOR) se declara
 * en SecurityConfig. La lectura sigue siendo GET /api/sync/catalogo.
 */
@RestController
@RequestMapping("/api/proyectos")
public class ProjectController {

    private final ProjectService proyectoService;

    public ProjectController(ProjectService proyectoService) {
        this.proyectoService = proyectoService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ProjectDto>> crear(@Valid @RequestBody ProjectRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(proyectoService.crear(req), "Proyecto creado"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ProjectDto>> actualizar(@PathVariable("id") Long id,
                                                               @Valid @RequestBody ProjectRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(proyectoService.actualizar(id, req), "Proyecto actualizado"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> eliminar(@PathVariable("id") Long id) {
        proyectoService.eliminar(id);
        return ResponseEntity.ok(ApiResponse.ok(null, "Proyecto eliminado"));
    }
}
