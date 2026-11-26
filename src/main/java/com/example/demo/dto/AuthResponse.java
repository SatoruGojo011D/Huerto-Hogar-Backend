package com.example.demo.dto;

// Respuesta del login y de la renovacion del token.
// token: se envia en cada peticion (Authorization: Bearer ...). refreshToken: sirve para pedir un token nuevo.
public record AuthResponse(
        String token,
        String refreshToken,
        String tipo,
        long expiraEnSegundos,
        String username,
        String rol,
        UsuarioResponse usuario) {
}
