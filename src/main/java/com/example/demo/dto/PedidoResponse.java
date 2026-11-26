package com.example.demo.dto;

import java.time.LocalDateTime;
import java.util.List;

public record PedidoResponse(
        Long id,
        String codigo,
        LocalDateTime fecha,
        String fechaEntrega,
        int estado,
        String estadoNombre,
        Long usuarioId,
        String clienteNombre,
        String clienteCorreo,
        String calle,
        String departamento,
        String region,
        String comuna,
        String indicaciones,
        long subtotal,
        long iva,
        long despacho,
        long total,
        List<DetallePedidoResponse> items) {
}
