package com.herdr.restaurant.service;

/** El recurso pedido no existe. El handler la mapea a 404. */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
