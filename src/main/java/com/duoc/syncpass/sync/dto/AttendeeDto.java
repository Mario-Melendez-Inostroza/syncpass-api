package com.duoc.syncpass.sync.dto;

import com.duoc.syncpass.model.Attendee;
import com.duoc.syncpass.model.enums.EnrollmentStatus;
import com.duoc.syncpass.model.enums.ParticipantType;

import java.time.Instant;

/** Sin datos personales: solo el código sintético y el tipo de participante (caso §3.2 y §5.1). */
public record AttendeeDto(
        Long id,
        String codigo,
        ParticipantType tipo,
        EnrollmentStatus estadoInscripcion,
        Instant actualizadoEn) {

    public static AttendeeDto de(Attendee a) {
        return new AttendeeDto(a.getId(), a.getCodigo(), a.getTipo(), a.getEstadoInscripcion(), a.getActualizadoEn());
    }
}
