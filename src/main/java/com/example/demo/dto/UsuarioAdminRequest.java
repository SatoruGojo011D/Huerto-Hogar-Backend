package com.example.demo.dto;

import com.example.demo.model.Rol;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Crear o editar un usuario desde el panel de administracion.
// La contraseña es obligatoria al crear y opcional al editar (vacia = no se cambia).
public record UsuarioAdminRequest(
        @NotBlank(message = "El nombre es obligatorio.")
        @Size(min = 3, max = 100, message = "El nombre debe tener entre 3 y 100 caracteres.") String nombre,
        @NotBlank(message = "El correo es obligatorio.")
        @Email(message = "El correo no es válido.")
        @Size(max = 120, message = "El correo es demasiado largo.") String correo,
        @Size(max = 72, message = "La contraseña es demasiado larga.") String password,
        @Pattern(regexp = "^$|^\\+?[0-9 ]{8,15}$", message = "El teléfono debe tener entre 8 y 15 dígitos.") String telefono,
        @Size(max = 200, message = "La dirección es demasiado larga.") String direccion,
        @NotNull(message = "Selecciona un rol.") Rol rol) {
}
