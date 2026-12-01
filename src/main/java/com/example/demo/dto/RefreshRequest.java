package com.example.demo.dto; // Paquete de los DTO.

import jakarta.validation.constraints.NotBlank; // Validacion: no vacio.

// JSON de POST /api/auth/refresh: trae el token de renovacion recibido en el login.
public record RefreshRequest(@NotBlank(message = "Falta el token de renovación.") String refreshToken) { // Token de renovacion obligatorio.
} // Fin del record.
