package com.example.demo.controller; // Paquete de los controladores REST.

import com.example.demo.dto.ReporteResponse; // Resumen de ventas.
import com.example.demo.service.PedidoService; // Logica de pedidos (calcula el reporte).
import io.swagger.v3.oas.annotations.Operation; // Documentacion del endpoint.
import io.swagger.v3.oas.annotations.security.SecurityRequirement; // Candado en Swagger.
import io.swagger.v3.oas.annotations.tags.Tag; // Grupo en Swagger.
import org.springframework.web.bind.annotation.GetMapping; // Ruta GET.
import org.springframework.web.bind.annotation.RequestMapping; // Ruta base.
import org.springframework.web.bind.annotation.RestController; // Controlador REST.

@RestController // Clase que responde JSON.
@RequestMapping("/api/reportes") // Rutas bajo /api/reportes.
@SecurityRequirement(name = "bearerAuth") // Todos los endpoints requieren token (solo ADMIN, ver SecurityConfig).
@Tag(name = "Reportes", description = "Resumen de ventas (ADMIN)") // Grupo en Swagger.
public class ReporteController { // Inicio del controlador.

    private final PedidoService pedidoService; // Servicio de pedidos.

    public ReporteController(PedidoService pedidoService) { // Spring inyecta el servicio.
        this.pedidoService = pedidoService; // Lo guarda.
    } // Fin del constructor.

    @GetMapping("/resumen") // GET /api/reportes/resumen.
    @Operation(summary = "Ventas, pedidos por estado y productos más vendidos") // Swagger.
    public ReporteResponse resumen() { // Sin parametros.
        return pedidoService.reporte(); // Calcula y devuelve el resumen.
    } // Fin de resumen.
} // Fin del controlador.
