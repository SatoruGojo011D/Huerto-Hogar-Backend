package com.example.demo.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Edicion del perfil propio. Para cambiar la contraseña hay que enviar la actual.
public record PerfilRequest(
        @NotBlank(message = "El nombre es obligatorio.")
        @Size(min = 3, max = 100, message = "El nombre debe tener entre 3 y 100 caracteres.") String nombre,
        @NotBlank(message = "El correo es obligatorio.")
        @Email(message = "El correo no es válido.")
        @Size(max = 120, message = "El correo es demasiado largo.") String correo,
        @Pattern(regexp = "^$|^\\+?[0-9 ]{8,15}$", message = "El teléfono debe tener entre 8 y 15 dígitos.") String telefono,
        @Size(max = 200, message = "La dirección es demasiado larga.") String direccion,
        String passwordActual,
        @Size(max = 72, message = "La contraseña es demasiado larga.") String passwordNueva) {
}
