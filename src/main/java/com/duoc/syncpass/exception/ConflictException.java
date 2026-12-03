package com.duoc.syncpass.exception;

/** La operación choca con el estado actual del dominio (p. ej. borrar un evento que ya tiene asistencias). Se traduce a 409. */
public class ConflictException extends RuntimeException {

    public ConflictException(String mensaje) {
        super(mensaje);
    }
}
