package com.example.demo.dto; // Paquete de los DTO.

// Una linea del pedido tal como se devuelve al frontend.
public record DetallePedidoResponse(Long productoId, String nombre, String imagenUrl, long precioOriginal, // Producto, nombre, imagen y precio sin descuento...
                                    long precioUnitario, int cantidad, long subtotal) { // ...precio cobrado, cantidad y subtotal.
} // Fin del record.
