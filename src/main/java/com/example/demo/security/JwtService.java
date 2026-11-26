package com.example.demo.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

// Crea y valida los tokens JWT.
// La clave viene de application.yml (jwt.secret), asi los tokens siguen siendo validos despues de reiniciar el servidor.
// Hay dos tipos de token:
//   - "access": se envia en cada peticion. Lleva el rol del usuario. Dura poco (jwt.expiration-ms).
//   - "refresh": solo sirve para pedir un token nuevo en POST /api/auth/refresh. Dura mas (jwt.refresh-expiration-ms).
@Service
public class JwtService {

    public static final String TIPO_ACCESS = "access";
    public static final String TIPO_REFRESH = "refresh";

    private final SecretKey secretKey;
    private final long expirationMs;
    private final long refreshExpirationMs;

    public JwtService(@Value("${jwt.secret}") String secret,
                      @Value("${jwt.expiration-ms}") long expirationMs,
                      @Value("${jwt.refresh-expiration-ms}") long refreshExpirationMs) {
        this.secretKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.expirationMs = expirationMs;
        this.refreshExpirationMs = refreshExpirationMs;
    }

    // Token de acceso con el rol ("ADMIN" o "USER") dentro.
    public String generateToken(String username, String rol) {
        return construir(username, TIPO_ACCESS, expirationMs, rol);
    }

    // Token de renovacion: no lleva rol; al renovar, el rol se vuelve a leer de la base de datos.
    public String generateRefreshToken(String username) {
        return construir(username, TIPO_REFRESH, refreshExpirationMs, null);
    }

    public long getExpirationSeconds() {
        return expirationMs / 1000;
    }

    // Lee y verifica el token (firma y vencimiento). Lanza JwtException si no es valido.
    public Claims parse(String token) throws JwtException {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public static boolean esDeTipo(Claims claims, String tipo) {
        return tipo.equals(claims.get("tipo", String.class));
    }

    private String construir(String username, String tipo, long duracionMs, String rol) {
        Date ahora = new Date();
        var builder = Jwts.builder()
                .subject(username)
                .claim("tipo", tipo)
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + duracionMs));
        if (rol != null) builder.claim("rol", rol);
        return builder.signWith(secretKey).compact();
    }
}
