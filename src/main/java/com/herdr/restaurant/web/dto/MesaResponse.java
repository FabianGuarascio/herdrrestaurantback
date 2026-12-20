package com.herdr.restaurant.web.dto;

public record MesaResponse(
        Long id,
        Integer numero,
        Integer capacidad,
        String estado,
        Integer comensales,
        Long comandaAbiertaId) {
}
