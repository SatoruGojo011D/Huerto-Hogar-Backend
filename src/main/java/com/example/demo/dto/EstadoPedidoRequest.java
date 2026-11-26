package com.example.demo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// 1 Confirmado, 2 En preparacion, 3 En camino, 4 Entregado.
public record EstadoPedidoRequest(
        @NotNull(message = "Falta el estado.")
        @Min(value = 1, message = "Estado no válido.")
        @Max(value = 4, message = "Estado no válido.") Integer estado) {
}
