package com.example.demo.controller; // Paquete de los controladores REST (reciben las peticiones HTTP).

import com.example.demo.dto.AuthResponse; // Respuesta con los tokens.
import com.example.demo.dto.LoginRequest; // Datos del login.
import com.example.demo.dto.RefreshRequest; // Datos para renovar el token.
import com.example.demo.dto.RegistroRequest; // Datos del registro.
import com.example.demo.dto.UsuarioResponse; // Perfil del usuario.
import com.example.demo.exception.ApiException; // Error con codigo HTTP.
import com.example.demo.model.Usuario; // Entidad usuario.
import com.example.demo.repository.UsuarioRepository; // Acceso a la tabla usuario.
import com.example.demo.security.JwtService; // Crea y valida tokens.
import com.example.demo.service.UsuarioService; // Logica de usuarios.
import io.jsonwebtoken.Claims; // Contenido del token.
import io.jsonwebtoken.JwtException; // Error de token invalido.
import io.swagger.v3.oas.annotations.Operation; // Describe un endpoint en Swagger.
import io.swagger.v3.oas.annotations.security.SecurityRequirement; // Muestra el candado (requiere token) en Swagger.
import io.swagger.v3.oas.annotations.tags.Tag; // Agrupa endpoints en Swagger.
import jakarta.validation.Valid; // Activa las validaciones del DTO.
import org.springframework.http.HttpStatus; // Codigos HTTP.
import org.springframework.security.authentication.AuthenticationManager; // Comprueba usuario y contraseña.
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken; // Credenciales a comprobar.
import org.springframework.security.core.Authentication; // Usuario autenticado.
import org.springframework.security.core.AuthenticationException; // Error de credenciales.
import org.springframework.web.bind.annotation.*; // @RestController, @PostMapping, @RequestBody, etc.

@RestController // Clase que responde JSON.
@RequestMapping("/api/auth") // Todas las rutas empiezan con /api/auth.
@Tag(name = "Autenticación", description = "Login, registro, renovación del token y datos de la sesión") // Grupo en Swagger.
public class AuthController { // Inicio del controlador.

    // Mismo mensaje si el usuario no existe o si la contraseña es incorrecta: no permite adivinar usuarios.
    private static final String CREDENCIALES_INVALIDAS = "Usuario o contraseña incorrectos."; // Mensaje de error del login.

    private final AuthenticationManager authenticationManager; // Comprueba las credenciales.
    private final UsuarioRepository usuarioRepository; // Busca usuarios.
    private final UsuarioService usuarioService; // Registro y perfil.
    private final JwtService jwtService; // Genera y lee tokens.

    public AuthController(AuthenticationManager authenticationManager, UsuarioRepository usuarioRepository, // Spring inyecta...
                          UsuarioService usuarioService, JwtService jwtService) { // ...todas las dependencias.
        this.authenticationManager = authenticationManager; // Guarda el autenticador.
        this.usuarioRepository = usuarioRepository; // Guarda el repositorio.
        this.usuarioService = usuarioService; // Guarda el servicio.
        this.jwtService = jwtService; // Guarda el servicio JWT.
    } // Fin del constructor.

    @PostMapping("/login") // POST /api/auth/login.
    @Operation(summary = "Iniciar sesión", description = "Acepta el usuario o el correo. Devuelve el token de acceso, el de renovación y el rol.") // Documentacion Swagger.
    public AuthResponse login(@Valid @RequestBody LoginRequest datos) { // Recibe y valida el JSON {username, password}.
        Authentication auth; // Resultado de la autenticacion.
        try { // Intenta autenticar.
            auth = authenticationManager.authenticate( // Spring busca al usuario y compara la contraseña con BCrypt.
                    new UsernamePasswordAuthenticationToken(datos.username().trim(), datos.password())); // Credenciales recibidas.
        } catch (AuthenticationException e) { // Usuario inexistente o contraseña incorrecta.
            throw new ApiException(HttpStatus.UNAUTHORIZED, CREDENCIALES_INVALIDAS); // Responde 401.
        } // Fin del try/catch.
        Usuario usuario = usuarioRepository.findByUsername(auth.getName()) // Carga el usuario autenticado.
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, CREDENCIALES_INVALIDAS)); // Por seguridad, 401 si no aparece.
        return emitirTokens(usuario); // Devuelve los tokens y los datos del usuario.
    } // Fin de login.

    @PostMapping("/registro") // POST /api/auth/registro.
    @ResponseStatus(HttpStatus.CREATED) // Responde 201 Created.
    @Operation(summary = "Crear cuenta de cliente (registro público)", // Swagger.
            description = "Público, no necesita token. Crea una cuenta con rol USER; el correo será su usuario de login. " // Descripcion...
                    + "Para crear usuarios con rol ADMIN se usa POST /api/usuarios (solo administradores).") // ...con la diferencia con el admin.
    @Tag(name = "Autenticación") // Aparece en el grupo "Autenticación"...
    @Tag(name = "Usuarios") // ...y tambien en "Usuarios", junto a la cuenta propia.
    public UsuarioResponse registrar(@Valid @RequestBody RegistroRequest datos) { // Recibe y valida el registro.
        return usuarioService.registrar(datos); // Crea el cliente y devuelve su perfil.
    } // Fin de registrar.

    @PostMapping("/refresh") // POST /api/auth/refresh.
    @Operation(summary = "Renovar el token", description = "Recibe el refreshToken y entrega un token de acceso nuevo (y un refreshToken nuevo). El rol se vuelve a leer de la base de datos.") // Swagger.
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest datos) { // Recibe {refreshToken}.
        try { // Intenta validar el token de renovacion.
            Claims claims = jwtService.parse(datos.refreshToken()); // Verifica firma y vencimiento.
            if (!JwtService.esDeTipo(claims, JwtService.TIPO_REFRESH)) throw new JwtException("No es un token de renovación"); // Rechaza un token "access".
            Usuario usuario = usuarioRepository.findByUsername(claims.getSubject()) // Busca al dueño del token...
                    .orElseThrow(() -> new JwtException("El usuario ya no existe")); // ...si fue eliminado, falla.
            return emitirTokens(usuario); // Entrega tokens nuevos con el rol actual.
        } catch (JwtException | IllegalArgumentException e) { // Token invalido o vencido.
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Tu sesión expiró. Inicia sesión otra vez."); // Responde 401.
        } // Fin del try/catch.
    } // Fin de refresh.

    // Datos del usuario dueño del token. El frontend lo usa al recargar la página para confirmar la sesión y el rol.
    @GetMapping("/me") // GET /api/auth/me.
    @SecurityRequirement(name = "bearerAuth") // Requiere token (candado en Swagger).
    @Operation(summary = "Usuario de la sesión actual") // Swagger.
    public UsuarioResponse me(Authentication authentication) { // Spring entrega el usuario que dejo JwtFilter.
        return usuarioService.perfil(authentication.getName()); // Devuelve su perfil.
    } // Fin de me.

    private AuthResponse emitirTokens(Usuario usuario) { // Arma la respuesta del login/refresh.
        String rol = usuario.getRol().name(); // "ADMIN" o "USER".
        return new AuthResponse( // Crea la respuesta:
                jwtService.generateToken(usuario.getUsername(), rol), // token de acceso con el rol,
                jwtService.generateRefreshToken(usuario.getUsername()), // token de renovacion,
                "Bearer", // tipo de token,
                jwtService.getExpirationSeconds(), // segundos de validez,
                usuario.getUsername(), // usuario,
                rol, // rol,
                UsuarioResponse.de(usuario)); // y datos del perfil.
    } // Fin de emitirTokens.
} // Fin del controlador.
