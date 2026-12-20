package com.herdr.restaurant.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record OcuparMesaRequest(
        @NotNull(message = "comensales es obligatorio")
        @Min(value = 1, message = "comensales debe ser al menos 1")
        Integer comensales) {
}
