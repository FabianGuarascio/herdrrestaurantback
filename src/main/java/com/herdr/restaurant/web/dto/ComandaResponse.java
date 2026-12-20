package com.herdr.restaurant.web.dto;

import java.util.List;

public record ComandaResponse(
        Long id,
        Long mesaId,
        String estado,
        List<ComandaItemResponse> items,
        double total,
        String creadaEn) {
}
