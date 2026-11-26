package com.example.demo.dto;

import java.util.List;
import java.util.Map;

// Resumen de ventas para el dashboard y la pagina de reportes del panel.
public record ReporteResponse(
        long ventasTotales,
        long cantidadPedidos,
        long ticketPromedio,
        long productosVendidos,
        long usuariosRegistrados,
        long productosEnCatalogo,
        long productosStockCritico,
        Map<String, Long> pedidosPorEstado,
        List<ProductoVendido> masVendidos) {

    public record ProductoVendido(String nombre, long unidades, long ventas) {
    }
}
