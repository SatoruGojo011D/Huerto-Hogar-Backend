package com.example.demo.controller;

import com.example.demo.dto.EstadoPedidoRequest;
import com.example.demo.dto.PedidoRequest;
import com.example.demo.dto.PedidoResponse;
import com.example.demo.dto.SeguimientoResponse;
import com.example.demo.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pedidos")
@Tag(name = "Pedidos", description = "Checkout, seguimiento y administración de pedidos")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Crear pedido (checkout)",
            description = "Público. Si se envía un token, el pedido queda asociado a esa cuenta. El servidor calcula precios, IVA y despacho, y descuenta el stock.")
    public PedidoResponse crear(@Valid @RequestBody PedidoRequest datos, Authentication authentication) {
        boolean conCuenta = authentication != null && !(authentication instanceof AnonymousAuthenticationToken);
        return pedidoService.crear(datos, conCuenta ? authentication.getName() : null);
    }

    @GetMapping("/seguimiento/{codigo}")
    @Operation(summary = "Seguimiento por código (público)", description = "Solo entrega el estado del pedido, sin datos personales.")
    public SeguimientoResponse seguimiento(@PathVariable String codigo) {
        return pedidoService.seguimiento(codigo);
    }

    @GetMapping("/mis-pedidos")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Pedidos del usuario de la sesión")
    public List<PedidoResponse> misPedidos(Authentication authentication) {
        return pedidoService.misPedidos(authentication.getName());
    }

    @GetMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Listar todos los pedidos (ADMIN)")
    public List<PedidoResponse> listar() {
        return pedidoService.listar();
    }

    @GetMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Obtener un pedido (ADMIN)")
    public PedidoResponse obtener(@PathVariable Long id) {
        return pedidoService.obtener(id);
    }

    @PutMapping("/{id}/estado")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Cambiar el estado de un pedido (ADMIN)", description = "1 Confirmado, 2 En preparación, 3 En camino, 4 Entregado.")
    public PedidoResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoPedidoRequest datos) {
        return pedidoService.cambiarEstado(id, datos.estado());
    }
}
