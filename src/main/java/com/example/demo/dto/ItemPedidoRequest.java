package com.example.demo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// Un producto del carrito. Solo se envian el id y la cantidad: el precio lo pone el servidor.
public record ItemPedidoRequest(
        @NotNull(message = "Falta el producto.") Long productoId,
        @NotNull(message = "Falta la cantidad.")
        @Min(value = 1, message = "La cantidad mínima es 1.")
        @Max(value = 100, message = "La cantidad máxima por producto es 100.") Integer cantidad) {
}
