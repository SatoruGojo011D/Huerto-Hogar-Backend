package com.example.demo.dto; // Paquete de los DTO.

import jakarta.validation.constraints.Max; // Validacion: valor maximo.
import jakarta.validation.constraints.Min; // Validacion: valor minimo.
import jakarta.validation.constraints.NotNull; // Validacion: no puede ser null.

// 1 Confirmado, 2 En preparacion, 3 En camino, 4 Entregado.
public record EstadoPedidoRequest( // JSON de PUT /api/pedidos/{id}/estado.
        @NotNull(message = "Falta el estado.") // Obligatorio.
        @Min(value = 1, message = "Estado no válido.") // Minimo 1.
        @Max(value = 4, message = "Estado no válido.") Integer estado) { // Maximo 4.
} // Fin del record.
