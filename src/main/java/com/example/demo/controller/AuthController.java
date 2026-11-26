package com.example.demo.controller;

import com.example.demo.dto.AuthResponse;
import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.RefreshRequest;
import com.example.demo.dto.RegistroRequest;
import com.example.demo.dto.UsuarioResponse;
import com.example.demo.exception.ApiException;
import com.example.demo.model.Usuario;
import com.example.demo.repository.UsuarioRepository;
import com.example.demo.security.JwtService;
import com.example.demo.service.UsuarioService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación", description = "Login, registro, renovación del token y datos de la sesión")
public class AuthController {

    // Mismo mensaje si el usuario no existe o si la contraseña es incorrecta: no permite adivinar usuarios.
    private static final String CREDENCIALES_INVALIDAS = "Usuario o contraseña incorrectos.";

    private final AuthenticationManager authenticationManager;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;
    private final JwtService jwtService;

    public AuthController(AuthenticationManager authenticationManager, UsuarioRepository usuarioRepository,
                          UsuarioService usuarioService, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión", description = "Acepta el usuario o el correo. Devuelve el token de acceso, el de renovación y el rol.")
    public AuthResponse login(@Valid @RequestBody LoginRequest datos) {
        Authentication auth;
        try {
            auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(datos.username().trim(), datos.password()));
        } catch (AuthenticationException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, CREDENCIALES_INVALIDAS);
        }
        Usuario usuario = usuarioRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, CREDENCIALES_INVALIDAS));
        return emitirTokens(usuario);
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar un cliente", description = "Crea una cuenta con rol USER. El correo será su usuario de login.")
    public UsuarioResponse registrar(@Valid @RequestBody RegistroRequest datos) {
        return usuarioService.registrar(datos);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renovar el token", description = "Recibe el refreshToken y entrega un token de acceso nuevo (y un refreshToken nuevo). El rol se vuelve a leer de la base de datos.")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest datos) {
        try {
            Claims claims = jwtService.parse(datos.refreshToken());
            if (!JwtService.esDeTipo(claims, JwtService.TIPO_REFRESH)) throw new JwtException("No es un token de renovación");
            Usuario usuario = usuarioRepository.findByUsername(claims.getSubject())
                    .orElseThrow(() -> new JwtException("El usuario ya no existe"));
            return emitirTokens(usuario);
        } catch (JwtException | IllegalArgumentException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Tu sesión expiró. Inicia sesión otra vez.");
        }
    }

    // Datos del usuario dueño del token. El frontend lo usa al recargar la página para confirmar la sesión y el rol.
    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Usuario de la sesión actual")
    public UsuarioResponse me(Authentication authentication) {
        return usuarioService.perfil(authentication.getName());
    }

    private AuthResponse emitirTokens(Usuario usuario) {
        String rol = usuario.getRol().name();
        return new AuthResponse(
                jwtService.generateToken(usuario.getUsername(), rol),
                jwtService.generateRefreshToken(usuario.getUsername()),
                "Bearer",
                jwtService.getExpirationSeconds(),
                usuario.getUsername(),
                rol,
                UsuarioResponse.de(usuario));
    }
}
