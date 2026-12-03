package com.example.demo.controller; // Paquete de los controladores REST.

import com.example.demo.dto.EstadoPedidoRequest; // Nuevo estado de un pedido.
import com.example.demo.dto.PedidoRequest; // Datos del checkout.
import com.example.demo.dto.PedidoResponse; // Pedido completo.
import com.example.demo.dto.SeguimientoResponse; // Estado publico de un pedido.
import com.example.demo.service.PedidoService; // Logica de pedidos.
import io.swagger.v3.oas.annotations.Operation; // Documentacion del endpoint.
import io.swagger.v3.oas.annotations.security.SecurityRequirement; // Candado en Swagger.
import io.swagger.v3.oas.annotations.tags.Tag; // Grupo en Swagger.
import jakarta.validation.Valid; // Activa las validaciones.
import org.springframework.http.HttpStatus; // Codigos HTTP.
import org.springframework.security.authentication.AnonymousAuthenticationToken; // Usuario anonimo (sin token).
import org.springframework.security.core.Authentication; // Usuario autenticado.
import org.springframework.web.bind.annotation.*; // Anotaciones web.

import java.util.List; // Lista.

@RestController // Clase que responde JSON.
@RequestMapping("/api/pedidos") // Rutas bajo /api/pedidos.
@Tag(name = "Pedidos", description = "Checkout, seguimiento y administración de pedidos") // Grupo en Swagger.
public class PedidoController { // Inicio del controlador.

    private final PedidoService pedidoService; // Servicio de pedidos.

    public PedidoController(PedidoService pedidoService) { // Spring inyecta el servicio.
        this.pedidoService = pedidoService; // Lo guarda.
    } // Fin del constructor.

    @PostMapping // POST /api/pedidos (publico).
    @ResponseStatus(HttpStatus.CREATED) // Responde 201.
    @SecurityRequirement(name = "bearerAuth") // El token es opcional; si viene, el pedido queda asociado a la cuenta.
    @Operation(summary = "Crear pedido (checkout)", // Swagger.
            description = "Público. Si se envía un token, el pedido queda asociado a esa cuenta. El servidor calcula precios, IVA y despacho, y descuenta el stock.") // Descripcion.
    public PedidoResponse crear(@Valid @RequestBody PedidoRequest datos, Authentication authentication) { // Recibe el checkout y (si hay) el usuario.
        boolean conCuenta = authentication != null && !(authentication instanceof AnonymousAuthenticationToken); // true si vino un token valido.
        return pedidoService.crear(datos, conCuenta ? authentication.getName() : null); // Crea el pedido con o sin usuario.
    } // Fin de crear.

    @GetMapping("/seguimiento/{codigo}") // GET /api/pedidos/seguimiento/HH-12345 (publico).
    @Operation(summary = "Seguimiento por código (público)", description = "Solo entrega el estado del pedido, sin datos personales.") // Swagger.
    public SeguimientoResponse seguimiento(@PathVariable String codigo) { // Toma el codigo de la URL.
        return pedidoService.seguimiento(codigo); // Devuelve el estado.
    } // Fin de seguimiento.

    @GetMapping("/mis-pedidos") // GET /api/pedidos/mis-pedidos (cualquier usuario con token).
    @SecurityRequirement(name = "bearerAuth") // Requiere token.
    @Operation(summary = "Pedidos del usuario de la sesión") // Swagger.
    public List<PedidoResponse> misPedidos(Authentication authentication) { // Usuario del token.
        return pedidoService.misPedidos(authentication.getName()); // Sus pedidos.
    } // Fin de misPedidos.

    @GetMapping("/boleta/{codigo}") // GET /api/pedidos/boleta/HH-12345 (cualquier usuario con token).
    @SecurityRequirement(name = "bearerAuth") // Requiere token.
    @Operation(summary = "Detalle de la boleta por código", // Swagger.
            description = "Devuelve la boleta completa (cliente, dirección, productos, IVA, despacho y total). El cliente solo ve sus propias boletas; el admin ve cualquiera. Una boleta ajena responde 404.") // Descripcion.
    public PedidoResponse boleta(@PathVariable String codigo, Authentication authentication) { // Codigo de la URL y usuario del token.
        boolean esAdmin = authentication.getAuthorities().stream() // Revisa los roles del token...
                .anyMatch(rol -> rol.getAuthority().equals("ROLE_ADMIN")); // ...true si es administrador.
        return pedidoService.boleta(codigo, authentication.getName(), esAdmin); // Boleta propia (o cualquiera si es admin).
    } // Fin de boleta.

    @GetMapping // GET /api/pedidos (solo ADMIN).
    @SecurityRequirement(name = "bearerAuth") // Requiere token.
    @Operation(summary = "Listar todos los pedidos (ADMIN)") // Swagger.
    public List<PedidoResponse> listar() { // Sin parametros.
        return pedidoService.listar(); // Todos los pedidos.
    } // Fin de listar.

    @GetMapping("/{id}") // GET /api/pedidos/{id} (solo ADMIN).
    @SecurityRequirement(name = "bearerAuth") // Requiere token.
    @Operation(summary = "Obtener un pedido (ADMIN)") // Swagger.
    public PedidoResponse obtener(@PathVariable Long id) { // Toma el id de la URL.
        return pedidoService.obtener(id); // Devuelve el pedido o 404.
    } // Fin de obtener.

    @PutMapping("/{id}/estado") // PUT /api/pedidos/{id}/estado (solo ADMIN).
    @SecurityRequirement(name = "bearerAuth") // Requiere token.
    @Operation(summary = "Cambiar el estado de un pedido (ADMIN)", description = "1 Confirmado, 2 En preparación, 3 En camino, 4 Entregado.") // Swagger.
    public PedidoResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoPedidoRequest datos) { // Id y {estado}.
        return pedidoService.cambiarEstado(id, datos.estado()); // Cambia el estado.
    } // Fin de cambiarEstado.
} // Fin del controlador.
