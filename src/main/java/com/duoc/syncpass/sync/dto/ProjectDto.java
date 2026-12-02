package com.duoc.syncpass.sync.dto;

import com.duoc.syncpass.model.Project;
import com.duoc.syncpass.model.enums.ProjectStatus;

import java.time.Instant;
import java.time.LocalDate;

public record ProjectDto(
        Long id,
        String titulo,
        String descripcion,
        String areaTematica,
        String unidadVecinal,
        LocalDate fechaInicio,
        LocalDate fechaTermino,
        ProjectStatus estado,
        Instant actualizadoEn) {

    public static ProjectDto de(Project p) {
        return new ProjectDto(p.getId(), p.getTitulo(), p.getDescripcion(), p.getAreaTematica(),
                p.getUnidadVecinal(), p.getFechaInicio(), p.getFechaTermino(), p.getEstado(), p.getActualizadoEn());
    }
}
