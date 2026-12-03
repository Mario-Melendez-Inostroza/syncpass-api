package com.duoc.syncpass.sync.dto;

import com.duoc.syncpass.model.Event;

import java.time.Instant;

public record EventDto(
        Long id,
        Long proyectoId,
        String nombre,
        Instant fechaHoraProgramada,
        Integer cuposMaximos,
        Integer quorumMinimo,
        String recinto,
        Double latitud,
        Double longitud,
        Integer radioMetros,
        Instant actualizadoEn) {

    public static EventDto de(Event e) {
        return new EventDto(e.getId(), e.getProyecto().getId(), e.getNombre(), e.getFechaHoraProgramada(),
                e.getCuposMaximos(), e.getQuorumMinimo(), e.getRecinto(), e.getLatitud(), e.getLongitud(), e.getRadioMetros(),
                e.getActualizadoEn());
    }
}
