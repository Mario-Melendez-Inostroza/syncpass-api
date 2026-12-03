package com.duoc.syncpass.exception;

/** Un recurso del dominio SyncPass (p. ej. un evento) no existe. Se traduce a 404. */
public class RecordNotFoundException extends RuntimeException {

    public RecordNotFoundException(String mensaje) {
        super(mensaje);
    }
}
