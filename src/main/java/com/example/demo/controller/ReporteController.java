package com.example.demo.controller;

import com.example.demo.dto.ReporteResponse;
import com.example.demo.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reportes")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Reportes", description = "Resumen de ventas (ADMIN)")
public class ReporteController {

    private final PedidoService pedidoService;

    public ReporteController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @GetMapping("/resumen")
    @Operation(summary = "Ventas, pedidos por estado y productos más vendidos")
    public ReporteResponse resumen() {
        return pedidoService.reporte();
    }
}
