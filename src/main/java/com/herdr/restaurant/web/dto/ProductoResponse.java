package com.herdr.restaurant.web.dto;

public record ProductoResponse(
        Long id,
        String nombre,
        String categoria,
        double precio,
        int stock) {
}
