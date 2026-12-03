package com.example.demo.controller; // Paquete de los controladores REST.

import com.example.demo.dto.PerfilRequest; // Edicion del perfil propio.
import com.example.demo.dto.UsuarioResponse; // Perfil de un usuario.
import com.example.demo.service.UsuarioService; // Logica de usuarios.
import io.swagger.v3.oas.annotations.Operation; // Documentacion del endpoint.
import io.swagger.v3.oas.annotations.security.SecurityRequirement; // Candado en Swagger.
import io.swagger.v3.oas.annotations.tags.Tag; // Grupo en Swagger.
import jakarta.validation.Valid; // Activa las validaciones.
import org.springframework.security.core.Authentication; // Usuario autenticado.
import org.springframework.web.bind.annotation.*; // Anotaciones web.

// Cuenta propia del usuario que inicio sesion (cliente o admin): ver y editar su perfil.
// La administracion de otros usuarios (solo ADMIN) esta en AdminUsuarioController.
@RestController // Clase que responde JSON.
@RequestMapping("/api/usuarios") // Rutas bajo /api/usuarios.
@SecurityRequirement(name = "bearerAuth") // Todos los endpoints requieren token.
@Tag(name = "Usuarios", description = "Mi cuenta: crear mi cuenta de cliente (POST /api/auth/registro, público) y ver o editar mi perfil (cualquier rol con token)") // Grupo en Swagger.
public class UsuarioController { // Inicio del controlador.

    private final UsuarioService usuarioService; // Servicio de usuarios.

    public UsuarioController(UsuarioService usuarioService) { // Spring inyecta el servicio.
        this.usuarioService = usuarioService; // Lo guarda.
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
} // Fin del controlador.
