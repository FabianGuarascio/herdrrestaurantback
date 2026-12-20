package com.herdr.restaurant.service;

/**
 * No alcanza el stock de un producto para la cantidad pedida. Al extender
 * EstadoInvalidoException el handler la mapea a 409.
 */
public class StockInsuficienteException extends EstadoInvalidoException {

    public StockInsuficienteException(String nombreProducto, int disponible, int pedido) {
        super("Stock insuficiente de " + nombreProducto + ": quedan " + disponible
                + ", pediste " + pedido);
    }
}
