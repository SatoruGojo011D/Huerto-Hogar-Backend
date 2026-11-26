package com.example.demo.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

// Reglas de acceso de la API (quien puede llamar a cada ruta) y configuracion de JWT, CORS y BCrypt.
//
// Publico (sin token): login, registro, renovar token, Swagger, ver productos y categorias,
//                      crear un pedido (compra sin cuenta) y consultar el seguimiento por codigo.
// Cualquier usuario con token (ADMIN o USER): su perfil (/api/usuarios/me), sus pedidos y /api/auth/me.
// Solo ADMIN: crear/editar/eliminar productos y categorias, ver y cambiar el estado de todos los pedidos,
//             administrar usuarios y ver reportes.
@Configuration
public class SecurityConfig {

    private final JwtFilter jwtFilter;
    private final UserDetailsService userDetailsService;
    private final List<String> corsOrigins;

    public SecurityConfig(JwtFilter jwtFilter, UserDetailsService userDetailsService,
                          @Value("${app.cors-origins}") String corsOrigins) {
        this.jwtFilter = jwtFilter;
        this.userDetailsService = userDetailsService;
        this.corsOrigins = Arrays.stream(corsOrigins.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Comprueba usuario y contraseña en el login. Si el usuario no existe responde igual que con una
    // contraseña incorrecta (BadCredentialsException), asi no se puede adivinar que usuarios existen.
    @Bean
    public AuthenticationManager authenticationManager() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return new ProviderManager(authProvider);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .cors(cors -> cors.configurationSource(request -> {
                    CorsConfiguration config = new CorsConfiguration();
                    config.setAllowedOrigins(corsOrigins);
                    config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
                    config.setAllowedHeaders(List.of("*"));
                    return config;
                }))
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        // Swagger UI y la especificacion OpenAPI son publicas.
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        // Autenticacion
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/registro", "/api/auth/refresh").permitAll()
                        // Catalogo publico; solo ADMIN lo modifica.
                        .requestMatchers(HttpMethod.GET, "/api/productos/**", "/api/categorias/**").permitAll()
                        .requestMatchers("/api/productos/**", "/api/categorias/**").hasRole("ADMIN")
                        // Pedidos: comprar y rastrear es publico; ver los propios requiere token; el resto es ADMIN.
                        .requestMatchers(HttpMethod.POST, "/api/pedidos").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/pedidos/seguimiento/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/pedidos/mis-pedidos").authenticated()
                        .requestMatchers("/api/pedidos/**", "/api/reportes/**").hasRole("ADMIN")
                        // Usuarios: el perfil propio es de cualquier usuario con token; administrar usuarios es ADMIN.
                        .requestMatchers("/api/usuarios/me").authenticated()
                        .requestMatchers("/api/usuarios/**").hasRole("ADMIN")
                        // Cualquier otra ruta (por ejemplo /api/auth/me) requiere un token valido de cualquier rol.
                        .anyRequest().authenticated()
                )
                // Sin token (o token invalido) -> 401. Con token pero sin el rol necesario -> 403.
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, e) ->
                                escribirError(res, HttpServletResponse.SC_UNAUTHORIZED, "Debes iniciar sesión o tu sesión expiró."))
                        .accessDeniedHandler((req, res, e) ->
                                escribirError(res, HttpServletResponse.SC_FORBIDDEN, "No tienes permisos para realizar esta acción.")))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    private static void escribirError(HttpServletResponse res, int status, String mensaje) throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write("{\"error\":\"" + mensaje + "\"}");
    }
}
