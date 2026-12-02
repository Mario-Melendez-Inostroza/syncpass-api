package com.duoc.syncpass.enrollment;

import com.duoc.syncpass.enrollment.dto.MyProfileDto;
import com.duoc.syncpass.model.Attendee;
import com.duoc.syncpass.model.enums.ParticipantType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MyProfileDtoTest {

    @Test
    @DisplayName("el QR del asistente es ASISTENTE_{id}, el formato que lee la app del monitor")
    void qr() {
        Attendee a = new Attendee();
        a.setId(42L);
        a.setCodigo("REG-AB12CD34");
        a.setTipo(ParticipantType.VECINO);

        MyProfileDto dto = MyProfileDto.de(a);

        assertEquals(42L, dto.id());
        assertEquals("REG-AB12CD34", dto.codigo());
        assertEquals(ParticipantType.VECINO, dto.tipo());
        assertEquals("ASISTENTE_42", dto.qr());
    }
}
