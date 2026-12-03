package com.duoc.syncpass.sync.dto;

import com.duoc.syncpass.model.enums.ValidationStatus;

/**
 * Resultado individual de un registro del lote.
 *
 * @param indice  posición del registro en la petición (0-based). Permite correlacionar aunque el propio
 *                uuid sea lo que venía inválido.
 * @param id      id del servidor de la asistencia o de la encuesta, cuando existe.
 * @param detalle nombres de los campos inválidos (nunca sus valores), solo en DATOS_INVALIDOS.
 */
public record SyncResultItem(
        int indice,
        String uuid,
        ResultStatus estado,
        String motivo,
        Long id,
        ValidationStatus estadoValidacion,
        Integer distanciaMetros,
        String detalle) {

    public static SyncResultItem aceptado(int indice, String uuid, Long id,
                                             ValidationStatus estadoValidacion, Integer distanciaMetros) {
        return new SyncResultItem(indice, uuid, ResultStatus.ACEPTADO, null, id,
                estadoValidacion, distanciaMetros, null);
    }

    public static SyncResultItem duplicado(int indice, String uuid, String motivo, Long id) {
        return new SyncResultItem(indice, uuid, ResultStatus.DUPLICADO, motivo, id, null, null, null);
    }

    public static SyncResultItem rechazado(int indice, String uuid, String motivo) {
        return new SyncResultItem(indice, uuid, ResultStatus.RECHAZADO, motivo, null, null, null, null);
    }

    public static SyncResultItem invalido(int indice, String uuid, String camposInvalidos) {
        return new SyncResultItem(indice, uuid, ResultStatus.RECHAZADO, SyncReason.DATOS_INVALIDOS,
                null, null, null, camposInvalidos);
    }
}
