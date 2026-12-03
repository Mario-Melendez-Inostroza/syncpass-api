package com.duoc.syncpass.sync.dto;

import java.util.List;

public record SyncBatchResponse(int aceptados, int duplicados, int rechazados, List<SyncResultItem> resultados) {

    public static SyncBatchResponse de(List<SyncResultItem> resultados) {
        return new SyncBatchResponse(
                contar(resultados, ResultStatus.ACEPTADO),
                contar(resultados, ResultStatus.DUPLICADO),
                contar(resultados, ResultStatus.RECHAZADO),
                resultados);
    }

    private static int contar(List<SyncResultItem> resultados, ResultStatus estado) {
        return (int) resultados.stream().filter(r -> r.estado() == estado).count();
    }
}
