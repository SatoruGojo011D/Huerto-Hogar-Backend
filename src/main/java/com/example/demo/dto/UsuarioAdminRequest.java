package com.example.demo.dto; // Paquete de los DTO.

import com.example.demo.model.Rol; // Enum de roles.
import jakarta.validation.constraints.Email; // Validacion: formato de correo.
import jakarta.validation.constraints.NotBlank; // Validacion: no vacio.
import jakarta.validation.constraints.NotNull; // Validacion: no null.
import jakarta.validation.constraints.Pattern; // Validacion: expresion regular.
import jakarta.validation.constraints.Size; // Validacion: largo.

// Crear o editar un usuario desde el panel de administracion.
// La contraseña es obligatoria al crear y opcional al editar (vacia = no se cambia).
public record UsuarioAdminRequest( // JSON de POST y PUT /api/usuarios.
        @NotBlank(message = "El nombre es obligatorio.") // Nombre obligatorio...
        @Size(min = 3, max = 100, message = "El nombre debe tener entre 3 y 100 caracteres.") String nombre, // ...de 3 a 100 caracteres.
        @NotBlank(message = "El correo es obligatorio.") // Correo obligatorio...
        @Email(message = "El correo no es válido.") // ...con formato valido...
        @Size(max = 120, message = "El correo es demasiado largo.") String correo, // ...hasta 120 caracteres.
        @Size(max = 72, message = "La contraseña es demasiado larga.") String password, // Contraseña (la regla de obligatoriedad esta en UsuarioService).
        @Pattern(regexp = "^$|^\\+?[0-9 ]{8,15}$", message = "El teléfono debe tener entre 8 y 15 dígitos.") String telefono, // Telefono opcional.
        @Size(max = 200, message = "La dirección es demasiado larga.") String direccion, // Direccion opcional.
        @NotNull(message = "Selecciona un rol.") Rol rol) { // "ADMIN" o "USER" (obligatorio).
} // Fin del record.
