package com.duoc.syncpass.enrollment.dto;

import com.duoc.syncpass.model.Attendee;
import com.duoc.syncpass.model.enums.ParticipantType;

/** Lo que ve el asistente de sí mismo: su código sintético, su tipo y el texto de su QR (el que lee la app del monitor). */
public record MyProfileDto(Long id, String codigo, ParticipantType tipo, String qr) {

    public static MyProfileDto de(Attendee a) {
        return new MyProfileDto(a.getId(), a.getCodigo(), a.getTipo(), "ASISTENTE_" + a.getId());
    }
}
