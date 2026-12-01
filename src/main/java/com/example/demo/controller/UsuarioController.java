package com.example.demo.controller; // Paquete de los controladores REST.

import com.example.demo.dto.PedidoResponse; // Pedido completo.
import com.example.demo.dto.PerfilRequest; // Edicion del perfil propio.
import com.example.demo.dto.UsuarioAdminRequest; // Crear/editar usuario desde el panel.
import com.example.demo.dto.UsuarioResponse; // Perfil de un usuario.
import com.example.demo.service.PedidoService; // Logica de pedidos.
import com.example.demo.service.UsuarioService; // Logica de usuarios.
import io.swagger.v3.oas.annotations.Operation; // Documentacion del endpoint.
import io.swagger.v3.oas.annotations.security.SecurityRequirement; // Candado en Swagger.
import io.swagger.v3.oas.annotations.tags.Tag; // Grupo en Swagger.
import jakarta.validation.Valid; // Activa las validaciones.
import org.springframework.http.HttpStatus; // Codigos HTTP.
import org.springframework.security.core.Authentication; // Usuario autenticado.
import org.springframework.web.bind.annotation.*; // Anotaciones web.

import java.util.List; // Lista.

@RestController // Clase que responde JSON.
@RequestMapping("/api/usuarios") // Rutas bajo /api/usuarios.
@SecurityRequirement(name = "bearerAuth") // Todos los endpoints requieren token.
@Tag(name = "Usuarios", description = "Perfil propio (cualquier rol) y administración de usuarios (ADMIN)") // Grupo en Swagger.
public class UsuarioController { // Inicio del controlador.

    private final UsuarioService usuarioService; // Servicio de usuarios.
    private final PedidoService pedidoService; // Servicio de pedidos (historial).

    public UsuarioController(UsuarioService usuarioService, PedidoService pedidoService) { // Spring inyecta los servicios.
        this.usuarioService = usuarioService; // Guarda el servicio de usuarios.
        this.pedidoService = pedidoService; // Guarda el servicio de pedidos.
    } // Fin del constructor.

    @GetMapping("/me") // GET /api/usuarios/me (cualquier usuario con token).
    @Operation(summary = "Ver mi perfil") // Swagger.
    public UsuarioResponse miPerfil(Authentication authentication) { // Usuario del token.
        return usuarioService.perfil(authentication.getName()); // Su perfil.
    } // Fin de miPerfil.

    @PutMapping("/me") // PUT /api/usuarios/me (cualquier usuario con token).
    @Operation(summary = "Editar mi perfil", description = "Para cambiar la contraseña se debe enviar la contraseña actual.") // Swagger.
    public UsuarioResponse actualizarMiPerfil(@Valid @RequestBody PerfilRequest datos, Authentication authentication) { // JSON y usuario del token.
        return usuarioService.actualizarPerfil(authentication.getName(), datos); // Actualiza su perfil.
    } // Fin de actualizarMiPerfil.

    @GetMapping // GET /api/usuarios (solo ADMIN).
    @Operation(summary = "Listar usuarios (ADMIN)") // Swagger.
    public List<UsuarioResponse> listar() { // Sin parametros.
        return usuarioService.listar(); // Todos los usuarios.
    } // Fin de listar.

    @GetMapping("/{id}") // GET /api/usuarios/{id} (solo ADMIN).
    @Operation(summary = "Obtener un usuario (ADMIN)") // Swagger.
    public UsuarioResponse obtener(@PathVariable Long id) { // Id de la URL.
        return usuarioService.obtener(id); // El usuario o 404.
    } // Fin de obtener.

    @GetMapping("/{id}/pedidos") // GET /api/usuarios/{id}/pedidos (solo ADMIN).
    @Operation(summary = "Historial de compras de un usuario (ADMIN)") // Swagger.
    public List<PedidoResponse> historial(@PathVariable Long id) { // Id de la URL.
        return pedidoService.deUsuario(id); // Pedidos del usuario.
    } // Fin de historial.

    @PostMapping // POST /api/usuarios (solo ADMIN).
    @ResponseStatus(HttpStatus.CREATED) // Responde 201.
    @Operation(summary = "Crear usuario con rol (ADMIN)") // Swagger.
    public UsuarioResponse crear(@Valid @RequestBody UsuarioAdminRequest datos) { // Recibe y valida el JSON.
        return usuarioService.crear(datos); // Crea el usuario.
    } // Fin de crear.

    @PutMapping("/{id}") // PUT /api/usuarios/{id} (solo ADMIN).
    @Operation(summary = "Editar usuario (ADMIN)", description = "La contraseña es opcional; si va vacía no se cambia.") // Swagger.
    public UsuarioResponse actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioAdminRequest datos, Authentication authentication) { // Id, JSON y admin actual.
        return usuarioService.actualizar(id, datos, authentication.getName()); // Actualiza (impide cambiar el propio rol).
    } // Fin de actualizar.

    @DeleteMapping("/{id}") // DELETE /api/usuarios/{id} (solo ADMIN).
    @ResponseStatus(HttpStatus.NO_CONTENT) // Responde 204 sin cuerpo.
    @Operation(summary = "Eliminar usuario (ADMIN)", description = "Sus pedidos se conservan como compras sin cuenta.") // Swagger.
    public void eliminar(@PathVariable Long id, Authentication authentication) { // Id y admin actual.
        usuarioService.eliminar(id, authentication.getName()); // Elimina (impide borrarse a si mismo).
    } // Fin de eliminar.
} // Fin del controlador.
