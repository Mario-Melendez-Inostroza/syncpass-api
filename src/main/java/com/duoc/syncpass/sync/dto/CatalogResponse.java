package com.duoc.syncpass.sync.dto;

import java.time.Instant;
import java.util.List;

/**
 * @param servidorEn hora del servidor al armar la respuesta. El cliente la guarda y la manda como
 *                   ?desde= la próxima vez: se usa el reloj del servidor porque el del teléfono puede ir
 *                   desviado y haría perder filas.
 */
public record CatalogResponse(
        Instant servidorEn,
        List<ProjectDto> proyectos,
        List<EventDto> eventos,
        List<AttendeeDto> asistentes) {
}
