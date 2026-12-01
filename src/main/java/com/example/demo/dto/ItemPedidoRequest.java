package com.example.demo.dto; // Paquete de los DTO.

import jakarta.validation.constraints.Max; // Validacion: valor maximo.
import jakarta.validation.constraints.Min; // Validacion: valor minimo.
import jakarta.validation.constraints.NotNull; // Validacion: no puede ser null.

// Un producto del carrito. Solo se envian el id y la cantidad: el precio lo pone el servidor.
public record ItemPedidoRequest( // Elemento de la lista "items" del checkout.
        @NotNull(message = "Falta el producto.") Long productoId, // Id del producto (obligatorio).
        @NotNull(message = "Falta la cantidad.") // Cantidad obligatoria...
        @Min(value = 1, message = "La cantidad mínima es 1.") // ...minimo 1...
        @Max(value = 100, message = "La cantidad máxima por producto es 100.") Integer cantidad) { // ...maximo 100.
} // Fin del record.
