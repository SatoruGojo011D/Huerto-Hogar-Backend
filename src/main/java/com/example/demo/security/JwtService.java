package com.example.demo.security; // Paquete de seguridad.

import io.jsonwebtoken.Claims; // Contenido (payload) del token.
import io.jsonwebtoken.JwtException; // Error de token invalido.
import io.jsonwebtoken.Jwts; // Clase principal de JJWT para crear y leer tokens.
import io.jsonwebtoken.io.Decoders; // Decodifica texto Base64.
import io.jsonwebtoken.security.Keys; // Crea claves criptograficas.
import org.springframework.beans.factory.annotation.Value; // Lee valores de application.yml.
import org.springframework.stereotype.Service; // Marca la clase como servicio.

import javax.crypto.SecretKey; // Tipo de clave secreta (HMAC).
import java.util.Date; // Fecha para emision y vencimiento.

// Crea y valida los tokens JWT.
// La clave viene de application.yml (jwt.secret), asi los tokens siguen siendo validos despues de reiniciar el servidor.
// Hay dos tipos de token:
//   - "access": se envia en cada peticion. Lleva el rol del usuario. Dura poco (jwt.expiration-ms).
//   - "refresh": solo sirve para pedir un token nuevo en POST /api/auth/refresh. Dura mas (jwt.refresh-expiration-ms).
@Service // Spring crea una instancia y la inyecta en JwtFilter y AuthController.
public class JwtService { // Inicio de la clase.

    public static final String TIPO_ACCESS = "access"; // Valor del claim "tipo" para el token de acceso.
    public static final String TIPO_REFRESH = "refresh"; // Valor del claim "tipo" para el token de renovacion.

    private final SecretKey secretKey; // Clave con la que se firman y verifican los tokens.
    private final long expirationMs; // Duracion del token de acceso en milisegundos.
    private final long refreshExpirationMs; // Duracion del token de renovacion en milisegundos.

    public JwtService(@Value("${jwt.secret}") String secret, // Lee jwt.secret de application.yml.
                      @Value("${jwt.expiration-ms}") long expirationMs, // Lee jwt.expiration-ms (24 horas).
                      @Value("${jwt.refresh-expiration-ms}") long refreshExpirationMs) { // Lee jwt.refresh-expiration-ms (7 dias).
        this.secretKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret)); // Convierte el texto Base64 en una clave HMAC-SHA.
        this.expirationMs = expirationMs; // Guarda la duracion del acceso.
        this.refreshExpirationMs = refreshExpirationMs; // Guarda la duracion de la renovacion.
    } // Fin del constructor.

    // Token de acceso con el rol ("ADMIN" o "USER") dentro.
    public String generateToken(String username, String rol) { // Se llama al hacer login o refresh.
        return construir(username, TIPO_ACCESS, expirationMs, rol); // Arma un token "access" con rol.
    } // Fin de generateToken.

    // Token de renovacion: no lleva rol; al renovar, el rol se vuelve a leer de la base de datos.
    public String generateRefreshToken(String username) { // Se llama al hacer login o refresh.
        return construir(username, TIPO_REFRESH, refreshExpirationMs, null); // Arma un token "refresh" sin rol.
    } // Fin de generateRefreshToken.

    public long getExpirationSeconds() { // Duracion del token de acceso en segundos (para la respuesta del login).
        return expirationMs / 1000; // Convierte milisegundos a segundos.
    } // Fin de getExpirationSeconds.

    // Lee y verifica el token (firma y vencimiento). Lanza JwtException si no es valido.
    public Claims parse(String token) throws JwtException { // Recibe el token en texto.
        return Jwts.parser() // Crea un lector de tokens.
                .verifyWith(secretKey) // Indica la clave para comprobar la firma.
                .build() // Construye el lector.
                .parseSignedClaims(token) // Valida firma y fecha de vencimiento.
                .getPayload(); // Devuelve los datos de adentro (claims).
    } // Fin de parse.

    public static boolean esDeTipo(Claims claims, String tipo) { // Comprueba el claim "tipo".
        return tipo.equals(claims.get("tipo", String.class)); // true si coincide ("access" o "refresh").
    } // Fin de esDeTipo.

    private String construir(String username, String tipo, long duracionMs, String rol) { // Arma cualquier token.
        Date ahora = new Date(); // Fecha y hora actual.
        var builder = Jwts.builder() // Empieza a construir el token.
                .subject(username) // "sub": a quien pertenece el token.
                .claim("tipo", tipo) // Claim propio: "access" o "refresh".
                .issuedAt(ahora) // "iat": cuando se emitio.
                .expiration(new Date(ahora.getTime() + duracionMs)); // "exp": cuando vence.
        if (rol != null) builder.claim("rol", rol); // Solo el token de acceso lleva el rol.
        return builder.signWith(secretKey).compact(); // Firma con HS256 y lo convierte en texto "xxxxx.yyyyy.zzzzz".
    } // Fin de construir.
} // Fin de la clase.
