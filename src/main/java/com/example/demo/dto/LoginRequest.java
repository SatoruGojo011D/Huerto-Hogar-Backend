package com.example.demo.dto; // Paquete de los DTO.

import jakarta.validation.constraints.NotBlank; // Validacion: no puede ser null ni vacio.

// Datos de inicio de sesion. "username" acepta el nombre de usuario o el correo.
public record LoginRequest( // JSON de POST /api/auth/login.
        @NotBlank(message = "Ingresa tu usuario o correo.") String username, // "admin" o "cliente@gmail.com".
        @NotBlank(message = "Ingresa tu contraseña.") String password) { // Contraseña en texto (viaja solo en el login).
} // Fin del record.
