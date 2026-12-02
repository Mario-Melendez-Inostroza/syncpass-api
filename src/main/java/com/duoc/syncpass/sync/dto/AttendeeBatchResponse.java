package com.duoc.syncpass.sync.dto;

import java.util.List;

public record AttendeeBatchResponse(int aceptados, int duplicados, int rechazados,
                                     List<AttendeeResultItem> resultados) {

    public static AttendeeBatchResponse de(List<AttendeeResultItem> resultados) {
        return new AttendeeBatchResponse(
                contar(resultados, ResultStatus.ACEPTADO),
                contar(resultados, ResultStatus.DUPLICADO),
                contar(resultados, ResultStatus.RECHAZADO),
                resultados);
    }

    private static int contar(List<AttendeeResultItem> resultados, ResultStatus estado) {
        return (int) resultados.stream().filter(r -> r.estado() == estado).count();
    }
}
