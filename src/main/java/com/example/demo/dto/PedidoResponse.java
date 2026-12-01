package com.example.demo.dto; // Paquete de los DTO.

import java.time.LocalDateTime; // Fecha y hora.
import java.util.List; // Lista de lineas.

// Pedido completo tal como se devuelve al frontend (boleta).
public record PedidoResponse( // JSON de respuesta de los endpoints de pedidos.
        Long id, // Id interno.
        String codigo, // Codigo visible "HH-12345".
        LocalDateTime fecha, // Fecha de compra.
        String fechaEntrega, // Fecha de entrega elegida.
        int estado, // Estado numerico (1 a 4).
        String estadoNombre, // Estado en texto ("Confirmado"...).
        Long usuarioId, // Id del usuario dueño (null si fue sin cuenta).
        String clienteNombre, // Nombre del cliente.
        String clienteCorreo, // Correo del cliente.
        String calle, // Calle y numero.
        String departamento, // Departamento.
        String region, // Region.
        String comuna, // Comuna.
        String indicaciones, // Indicaciones.
        long subtotal, // Neto.
        long iva, // IVA.
        long despacho, // Costo de envio.
        long total, // Total a pagar.
        List<DetallePedidoResponse> items) { // Lineas del pedido.
} // Fin del record.
