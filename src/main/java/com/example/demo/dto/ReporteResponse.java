package com.example.demo.dto; // Paquete de los DTO.

import java.util.List; // Lista.
import java.util.Map; // Mapa clave-valor.

// Resumen de ventas para el dashboard y la pagina de reportes del panel.
public record ReporteResponse( // JSON de GET /api/reportes/resumen.
        long ventasTotales, // Suma de los totales de todos los pedidos.
        long cantidadPedidos, // Numero de pedidos.
        long ticketPromedio, // ventasTotales / cantidadPedidos.
        long productosVendidos, // Unidades vendidas en total.
        long usuariosRegistrados, // Numero de usuarios.
        long productosEnCatalogo, // Numero de productos.
        long productosStockCritico, // Productos con stock <= 10.
        Map<String, Long> pedidosPorEstado, // Ej. {"Confirmado": 3, "Entregado": 1}.
        List<ProductoVendido> masVendidos) { // Ranking de productos por unidades vendidas.

    public record ProductoVendido(String nombre, long unidades, long ventas) { // Fila del ranking: nombre, unidades y dinero vendido.
    } // Fin del record interno.
} // Fin del record.
