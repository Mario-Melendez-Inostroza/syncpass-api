package com.duoc.syncpass.sync.dto;

/**
 * Resultado de un alta del lote. A diferencia de {@link SyncResultItem} devuelve el id y el código que
 * asignó el servidor: el teléfono los necesita para reemplazar su asistente provisional.
 *
 * @param detalle nombres de los campos inválidos (nunca sus valores), solo en DATOS_INVALIDOS.
 */
public record AttendeeResultItem(
        int indice,
        String uuid,
        ResultStatus estado,
        String motivo,
        Long id,
        String codigo,
        String detalle) {

    public static AttendeeResultItem aceptado(int indice, String uuid, Long id, String codigo) {
        return new AttendeeResultItem(indice, uuid, ResultStatus.ACEPTADO, null, id, codigo, null);
    }

    public static AttendeeResultItem duplicado(int indice, String uuid, Long id, String codigo) {
        return new AttendeeResultItem(indice, uuid, ResultStatus.DUPLICADO, SyncReason.UUID_YA_REGISTRADO,
                id, codigo, null);
    }

    public static AttendeeResultItem invalido(int indice, String uuid, String camposInvalidos) {
        return new AttendeeResultItem(indice, uuid, ResultStatus.RECHAZADO, SyncReason.DATOS_INVALIDOS,
                null, null, camposInvalidos);
    }
}
