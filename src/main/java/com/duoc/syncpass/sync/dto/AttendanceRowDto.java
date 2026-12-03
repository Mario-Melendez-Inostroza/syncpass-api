package com.duoc.syncpass.sync.dto;

import com.duoc.syncpass.model.enums.EnrollmentStatus;
import com.duoc.syncpass.model.enums.ValidationStatus;
import com.duoc.syncpass.model.enums.ParticipantType;

import java.time.Instant;

/**
 * Una fila del reporte de asistencia de un evento (caso §2.4: reportes automáticos).
 *
 * Deliberadamente sin quién registró, coordenadas ni comentarios libres: el reporte no necesita datos que
 * identifiquen a nadie (caso §5.1). Satisfacción y utilidad son null si el asistente no respondió la encuesta.
 */
public record AttendanceRowDto(
        String codigo,
        ParticipantType tipo,
        EnrollmentStatus estadoInscripcion,
        Instant marcadoEn,
        ValidationStatus estadoValidacion,
        Integer distanciaMetros,
        Integer satisfaccion,
        Integer utilidad) {
}
