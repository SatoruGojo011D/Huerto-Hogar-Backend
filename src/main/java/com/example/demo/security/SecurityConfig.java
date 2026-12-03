package com.example.demo.security; // Paquete de seguridad.

import org.springframework.beans.factory.annotation.Value; // Lee valores de application.yml.
import org.springframework.context.annotation.Bean; // Marca un metodo que crea un objeto administrado por Spring.
import org.springframework.context.annotation.Configuration; // Marca la clase como configuracion.
import org.springframework.http.HttpMethod; // GET, POST, PUT, DELETE...
import org.springframework.http.MediaType; // Tipos de contenido (application/json).
import org.springframework.security.authentication.AuthenticationManager; // Comprueba usuario y contraseña.
import org.springframework.security.authentication.ProviderManager; // Implementacion de AuthenticationManager.
import org.springframework.security.authentication.dao.DaoAuthenticationProvider; // Autentica contra la base de datos.
import org.springframework.security.config.annotation.web.builders.HttpSecurity; // Constructor de las reglas de seguridad.
import org.springframework.security.config.http.SessionCreationPolicy; // Politica de sesiones.
import org.springframework.security.core.userdetails.UserDetailsService; // Busca usuarios (CustomUserDetailsService).
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder; // Encriptador BCrypt.
import org.springframework.security.crypto.password.PasswordEncoder; // Interfaz de encriptadores.
import org.springframework.security.web.SecurityFilterChain; // Cadena de filtros de seguridad.
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter; // Filtro de login de Spring (referencia de posicion).
import org.springframework.web.cors.CorsConfiguration; // Configuracion CORS.

import jakarta.servlet.http.HttpServletResponse; // Respuesta HTTP.
import java.io.IOException; // Error de escritura.
import java.util.Arrays; // Utilidades de arreglos.
import java.util.List; // Listas.

// Reglas de acceso de la API (quien puede llamar a cada ruta) y configuracion de JWT, CORS y BCrypt.
//
// Publico (sin token): login, registro, renovar token, Swagger, ver productos y categorias,
//                      crear un pedido (compra sin cuenta) y consultar el seguimiento por codigo.
// Cualquier usuario con token (ADMIN o USER): su perfil (/api/usuarios/me), sus pedidos y /api/auth/me.
// Solo ADMIN: crear/editar/eliminar productos y categorias, ver y cambiar el estado de todos los pedidos,
//             administrar usuarios y ver reportes.
@Configuration // Spring lee esta clase al arrancar.
public class SecurityConfig { // Inicio de la clase.

    private final JwtFilter jwtFilter; // Filtro que lee el token.
    private final UserDetailsService userDetailsService; // Busca usuarios en MySQL.
    private final List<String> corsOrigins; // Origenes permitidos (ej. http://localhost:5173).

    public SecurityConfig(JwtFilter jwtFilter, UserDetailsService userDetailsService, // Spring inyecta el filtro y el servicio...
                          @Value("${app.cors-origins}") String corsOrigins) { // ...y el texto app.cors-origins.
        this.jwtFilter = jwtFilter; // Guarda el filtro.
        this.userDetailsService = userDetailsService; // Guarda el servicio.
        this.corsOrigins = Arrays.stream(corsOrigins.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList(); // Separa por comas y quita espacios.
    } // Fin del constructor.

    @Bean // El objeto devuelto queda disponible para inyectar (UsuarioService, DataInitializer...).
    public PasswordEncoder passwordEncoder() { // Encriptador de contraseñas.
        return new BCryptPasswordEncoder(); // BCrypt: hash con sal, lento a proposito.
    } // Fin de passwordEncoder.

    // Comprueba usuario y contraseña en el login. Si el usuario no existe responde igual que con una
    // contraseña incorrecta (BadCredentialsException), asi no se puede adivinar que usuarios existen.
    @Bean // Lo usa AuthController.login().
    public AuthenticationManager authenticationManager() { // Crea el autenticador.
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(); // Proveedor que usa la base de datos.
        authProvider.setUserDetailsService(userDetailsService); // Como buscar al usuario.
        authProvider.setPasswordEncoder(passwordEncoder()); // Como comparar la contraseña (BCrypt).
        return new ProviderManager(authProvider); // Envuelve el proveedor en un AuthenticationManager.
    } // Fin de authenticationManager.

    @Bean // Define las reglas de seguridad HTTP.
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception { // Spring entrega el constructor HttpSecurity.
        return http // Empieza a configurar.
                .cors(cors -> cors.configurationSource(request -> { // Configura CORS (permite llamadas desde el frontend).
                    CorsConfiguration config = new CorsConfiguration(); // Nueva configuracion.
                    config.setAllowedOrigins(corsOrigins); // Solo los origenes de app.cors-origins.
                    config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")); // Metodos permitidos.
                    config.setAllowedHeaders(List.of("*")); // Cualquier header (incluye Authorization).
                    return config; // Devuelve la configuracion.
                })) // Fin de CORS.
                .csrf(csrf -> csrf.disable()) // Desactiva CSRF: no se usan cookies de sesion, solo JWT.
                .authorizeHttpRequests(auth -> auth // Reglas por ruta (se evaluan de arriba hacia abajo).
                        .requestMatchers("/error").permitAll() // La pagina de error interna es publica.
                        // Swagger UI y la especificacion OpenAPI son publicas.
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll() // Swagger sin token.
                        // Autenticacion
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/registro", "/api/auth/refresh").permitAll() // Login, registro y refresh sin token.
                        // Catalogo publico; solo ADMIN lo modifica.
                        .requestMatchers(HttpMethod.GET, "/api/productos/**", "/api/categorias/**").permitAll() // Ver productos y categorias: publico.
                        .requestMatchers("/api/productos/**", "/api/categorias/**").hasRole("ADMIN") // POST/PUT/DELETE: solo ADMIN.
                        // Pedidos: comprar y rastrear es publico; ver los propios requiere token; el resto es ADMIN.
                        .requestMatchers(HttpMethod.POST, "/api/pedidos").permitAll() // Crear un pedido: publico.
                        .requestMatchers(HttpMethod.GET, "/api/pedidos/seguimiento/**").permitAll() // Seguimiento por codigo: publico.
                        .requestMatchers(HttpMethod.GET, "/api/pedidos/mis-pedidos").authenticated() // Mis pedidos: cualquier usuario con token.
                        .requestMatchers(HttpMethod.GET, "/api/pedidos/boleta/**").authenticated() // Detalle de boleta: con token (PedidoService revisa que sea propia o de admin).
                        .requestMatchers("/api/pedidos/**", "/api/reportes/**").hasRole("ADMIN") // Resto de pedidos y reportes: solo ADMIN.
                        // Usuarios: el perfil propio es de cualquier usuario con token; administrar usuarios es ADMIN.
                        .requestMatchers("/api/usuarios/me").authenticated() // Mi perfil: cualquier usuario con token.
                        .requestMatchers("/api/usuarios/**").hasRole("ADMIN") // Administrar usuarios: solo ADMIN.
                        // Cualquier otra ruta (por ejemplo /api/auth/me) requiere un token valido de cualquier rol.
                        .anyRequest().authenticated() // Todo lo demas requiere token.
                ) // Fin de las reglas.
                // Sin token (o token invalido) -> 401. Con token pero sin el rol necesario -> 403.
                .exceptionHandling(ex -> ex // Respuestas personalizadas de seguridad.
                        .authenticationEntryPoint((req, res, e) -> // Cuando falta autenticacion...
                                escribirError(res, HttpServletResponse.SC_UNAUTHORIZED, "Debes iniciar sesión o tu sesión expiró.")) // ...responde 401.
                        .accessDeniedHandler((req, res, e) -> // Cuando el rol no alcanza...
                                escribirError(res, HttpServletResponse.SC_FORBIDDEN, "No tienes permisos para realizar esta acción."))) // ...responde 403.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)) // Sin sesiones en el servidor: cada peticion trae su token.
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class) // Ejecuta JwtFilter antes del filtro de login de Spring.
                .build(); // Construye la cadena de filtros.
    } // Fin de securityFilterChain.

    private static void escribirError(HttpServletResponse res, int status, String mensaje) throws IOException { // Escribe un error JSON a mano.
        res.setStatus(status); // Codigo HTTP (401 o 403).
        res.setContentType(MediaType.APPLICATION_JSON_VALUE); // Tipo application/json.
        res.setCharacterEncoding("UTF-8"); // Para que los acentos se vean bien.
        res.getWriter().write("{\"error\":\"" + mensaje + "\"}"); // Cuerpo: {"error":"mensaje"}.
    } // Fin de escribirError.
} // Fin de la clase.
