package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;

// Datos de inicio de sesion. "username" acepta el nombre de usuario o el correo.
public record LoginRequest(
        @NotBlank(message = "Ingresa tu usuario o correo.") String username,
        @NotBlank(message = "Ingresa tu contraseña.") String password) {
}
