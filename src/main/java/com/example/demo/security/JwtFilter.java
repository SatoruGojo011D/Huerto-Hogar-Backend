package com.example.demo.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

// Lee el header "Authorization: Bearer <token>" de cada peticion.
// Si el token es valido y de tipo "access", deja autenticado al usuario con su rol.
// Si falta, esta vencido o es invalido, la peticion sigue sin usuario: las rutas protegidas responden 401.
@Component
public class JwtFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                Claims claims = jwtService.parse(authHeader.substring(7));
                String rol = claims.get("rol", String.class);
                // Un token de renovacion no sirve para llamar a la API.
                if (JwtService.esDeTipo(claims, JwtService.TIPO_ACCESS) && claims.getSubject() != null && rol != null) {
                    // El rol viaja dentro del token; se entrega a Spring como ROLE_ADMIN o ROLE_USER.
                    var authToken = new UsernamePasswordAuthenticationToken(claims.getSubject(), null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + rol)));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            } catch (JwtException | IllegalArgumentException e) {
                // Token vencido, mal formado o con firma invalida: se ignora y la peticion queda sin autenticar.
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }
}
