package com.duoc.syncpass.attendee.dto;

import com.duoc.syncpass.model.enums.EnrollmentStatus;
import com.duoc.syncpass.model.enums.ParticipantType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** Cambia el tipo y la inscripción de un asistente. El código es su identidad y no se edita. */
@Data
public class AttendeeUpdateRequest {

    @NotNull
    private ParticipantType tipo;

    @NotNull
    private EnrollmentStatus estadoInscripcion;
}
