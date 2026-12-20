package com.herdr.restaurant.web.error;

/** Forma unica de error definida en API-CONTRACT.md. */
public record ErrorResponse(
        String timestamp,
        int status,
        String error,
        String message,
        String path) {
}
