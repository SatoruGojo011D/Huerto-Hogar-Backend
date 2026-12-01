package com.example.demo.security; // Paquete de seguridad.

import io.jsonwebtoken.Claims; // Datos que vienen dentro del token (subject, rol, tipo...).
import io.jsonwebtoken.JwtException; // Error de token invalido o vencido.
import jakarta.servlet.FilterChain; // Cadena de filtros: permite pasar la peticion al siguiente.
import jakarta.servlet.ServletException; // Error del servlet.
import jakarta.servlet.http.HttpServletRequest; // Peticion HTTP que llega.
import jakarta.servlet.http.HttpServletResponse; // Respuesta HTTP que se envia.
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken; // Objeto "usuario autenticado".
import org.springframework.security.core.authority.SimpleGrantedAuthority; // Rol ("ROLE_ADMIN").
import org.springframework.security.core.context.SecurityContextHolder; // Lugar donde Spring guarda quien esta autenticado.
import org.springframework.stereotype.Component; // Marca la clase como componente de Spring.
import org.springframework.web.filter.OncePerRequestFilter; // Filtro que se ejecuta una vez por peticion.

import java.io.IOException; // Error de entrada/salida.
import java.util.List; // Lista de roles.

// Lee el header "Authorization: Bearer <token>" de cada peticion.
// Si el token es valido y de tipo "access", deja autenticado al usuario con su rol.
// Si falta, esta vencido o es invalido, la peticion sigue sin usuario: las rutas protegidas responden 401.
@Component // Spring crea el filtro y SecurityConfig lo agrega a la cadena.
public class JwtFilter extends OncePerRequestFilter { // Hereda el comportamiento de "una vez por peticion".

    private final JwtService jwtService; // Servicio que valida el token.

    public JwtFilter(JwtService jwtService) { // Spring inyecta el JwtService.
        this.jwtService = jwtService; // Lo guarda en el campo.
    } // Fin del constructor.

    @Override // Sobrescribe el metodo del filtro.
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) // Se ejecuta en cada peticion.
            throws ServletException, IOException { // Errores que puede lanzar.

        String authHeader = request.getHeader("Authorization"); // Lee el header Authorization.
        if (authHeader != null && authHeader.startsWith("Bearer ") // Solo si viene con el formato "Bearer <token>"...
                && SecurityContextHolder.getContext().getAuthentication() == null) { // ...y nadie esta autenticado todavia.
            try { // Intenta leer el token.
                Claims claims = jwtService.parse(authHeader.substring(7)); // Quita "Bearer " (7 caracteres) y valida firma y vencimiento.
                String rol = claims.get("rol", String.class); // Lee el rol guardado en el token.
                // Un token de renovacion no sirve para llamar a la API.
                if (JwtService.esDeTipo(claims, JwtService.TIPO_ACCESS) && claims.getSubject() != null && rol != null) { // Debe ser "access", con usuario y rol.
                    // El rol viaja dentro del token; se entrega a Spring como ROLE_ADMIN o ROLE_USER.
                    var authToken = new UsernamePasswordAuthenticationToken(claims.getSubject(), null, // Usuario (subject), sin contraseña...
                            List.of(new SimpleGrantedAuthority("ROLE_" + rol))); // ...y con su rol.
                    SecurityContextHolder.getContext().setAuthentication(authToken); // Marca la peticion como autenticada.
                } // Fin del if de tipo de token.
            } catch (JwtException | IllegalArgumentException e) { // Si el token es invalido...
                // Token vencido, mal formado o con firma invalida: se ignora y la peticion queda sin autenticar.
                SecurityContextHolder.clearContext(); // Limpia cualquier autenticacion.
            } // Fin del try/catch.
        } // Fin del if del header.
        filterChain.doFilter(request, response); // Pasa la peticion al siguiente filtro (y luego al controlador).
    } // Fin de doFilterInternal.
} // Fin de la clase.
