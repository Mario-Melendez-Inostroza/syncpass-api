package com.duoc.syncpass.attendee.dto;

import com.duoc.syncpass.model.enums.EnrollmentStatus;
import com.duoc.syncpass.model.enums.ParticipantType;

/**
 * Una fila de la lista de asistentes del coordinador.
 *
 * @param totalAsistencias en cuántos eventos fue marcado.
 * @param creadoEnTerreno  true si lo dio de alta un monitor desde la app (llegó sin inscripción previa).
 */
public record AttendeeRowDto(
        Long id,
        String codigo,
        ParticipantType tipo,
        EnrollmentStatus estadoInscripcion,
        long totalAsistencias,
        boolean creadoEnTerreno) {
}
