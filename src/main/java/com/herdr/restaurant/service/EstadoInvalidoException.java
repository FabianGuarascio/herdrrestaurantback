package com.herdr.restaurant.service;

/** La operacion no es valida para el estado actual del recurso. Se mapea a 409. */
public class EstadoInvalidoException extends RuntimeException {

    public EstadoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
