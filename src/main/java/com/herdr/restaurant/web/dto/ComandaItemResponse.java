package com.herdr.restaurant.web.dto;

public record ComandaItemResponse(
        Long id,
        Long productoId,
        String nombreProducto,
        double precioUnitario,
        int cantidad,
        double subtotal) {
}
