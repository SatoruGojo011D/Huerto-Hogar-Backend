package com.example.demo.controller;

import com.example.demo.dto.PedidoResponse;
import com.example.demo.dto.PerfilRequest;
import com.example.demo.dto.UsuarioAdminRequest;
import com.example.demo.dto.UsuarioResponse;
import com.example.demo.service.PedidoService;
import com.example.demo.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Usuarios", description = "Perfil propio (cualquier rol) y administración de usuarios (ADMIN)")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final PedidoService pedidoService;

    public UsuarioController(UsuarioService usuarioService, PedidoService pedidoService) {
        this.usuarioService = usuarioService;
        this.pedidoService = pedidoService;
    }

    @GetMapping("/me")
    @Operation(summary = "Ver mi perfil")
    public UsuarioResponse miPerfil(Authentication authentication) {
        return usuarioService.perfil(authentication.getName());
    }

    @PutMapping("/me")
    @Operation(summary = "Editar mi perfil", description = "Para cambiar la contraseña se debe enviar la contraseña actual.")
    public UsuarioResponse actualizarMiPerfil(@Valid @RequestBody PerfilRequest datos, Authentication authentication) {
        return usuarioService.actualizarPerfil(authentication.getName(), datos);
    }

    @GetMapping
    @Operation(summary = "Listar usuarios (ADMIN)")
    public List<UsuarioResponse> listar() {
        return usuarioService.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un usuario (ADMIN)")
    public UsuarioResponse obtener(@PathVariable Long id) {
        return usuarioService.obtener(id);
    }

    @GetMapping("/{id}/pedidos")
    @Operation(summary = "Historial de compras de un usuario (ADMIN)")
    public List<PedidoResponse> historial(@PathVariable Long id) {
        return pedidoService.deUsuario(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear usuario con rol (ADMIN)")
    public UsuarioResponse crear(@Valid @RequestBody UsuarioAdminRequest datos) {
        return usuarioService.crear(datos);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar usuario (ADMIN)", description = "La contraseña es opcional; si va vacía no se cambia.")
    public UsuarioResponse actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioAdminRequest datos, Authentication authentication) {
        return usuarioService.actualizar(id, datos, authentication.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar usuario (ADMIN)", description = "Sus pedidos se conservan como compras sin cuenta.")
    public void eliminar(@PathVariable Long id, Authentication authentication) {
        usuarioService.eliminar(id, authentication.getName());
    }
}
