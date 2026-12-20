package com.herdr.restaurant.web.dto;

public record MovimientoStockResponse(
        Long id,
        Long productoId,
        String nombreProducto,
        String tipo,
        int cantidad,
        int stockResultante,
        String fecha) {
}
