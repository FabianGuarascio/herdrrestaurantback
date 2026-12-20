package com.herdr.restaurant.service;

/** Datos de entrada invalidos detectados en la capa de negocio. Se mapea a 400. */
public class DatosInvalidosException extends RuntimeException {

    public DatosInvalidosException(String mensaje) {
        super(mensaje);
    }
}
