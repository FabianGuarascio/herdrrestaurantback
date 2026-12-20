package com.herdr.restaurant.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record CrearComandaRequest(
        @NotNull(message = "mesaId es obligatorio")
        Long mesaId,

        @NotEmpty(message = "la comanda debe tener al menos un item")
        List<@Valid ItemRequest> items) {
}
