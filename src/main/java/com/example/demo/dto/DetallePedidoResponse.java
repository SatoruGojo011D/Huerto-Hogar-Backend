package com.example.demo.dto;

public record DetallePedidoResponse(Long productoId, String nombre, String imagenUrl, long precioOriginal,
                                    long precioUnitario, int cantidad, long subtotal) {
}
