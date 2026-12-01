package com.example.demo.dto; // Paquete de los DTO (objetos que entran y salen como JSON).

// Respuesta del login y de la renovacion del token.
// token: se envia en cada peticion (Authorization: Bearer ...). refreshToken: sirve para pedir un token nuevo.
public record AuthResponse( // record = clase inmutable con constructor, getters, equals y toString automaticos.
        String token, // Token de acceso (dura 1 hora).
        String refreshToken, // Token de renovacion (dura 7 dias).
        String tipo, // Siempre "Bearer".
        long expiraEnSegundos, // Segundos que dura el token de acceso (3600).
        String username, // Usuario de login.
        String rol, // "ADMIN" o "USER".
        UsuarioResponse usuario) { // Datos del perfil del usuario.
} // Fin del record.
