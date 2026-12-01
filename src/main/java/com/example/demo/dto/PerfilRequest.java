package com.example.demo.dto; // Paquete de los DTO.

import jakarta.validation.constraints.Email; // Validacion: formato de correo.
import jakarta.validation.constraints.NotBlank; // Validacion: no vacio.
import jakarta.validation.constraints.Pattern; // Validacion: expresion regular.
import jakarta.validation.constraints.Size; // Validacion: largo.

// Edicion del perfil propio. Para cambiar la contraseña hay que enviar la actual.
public record PerfilRequest( // JSON de PUT /api/usuarios/me.
        @NotBlank(message = "El nombre es obligatorio.") // Nombre obligatorio...
        @Size(min = 3, max = 100, message = "El nombre debe tener entre 3 y 100 caracteres.") String nombre, // ...de 3 a 100 caracteres.
        @NotBlank(message = "El correo es obligatorio.") // Correo obligatorio...
        @Email(message = "El correo no es válido.") // ...con formato valido...
        @Size(max = 120, message = "El correo es demasiado largo.") String correo, // ...hasta 120 caracteres.
        @Pattern(regexp = "^$|^\\+?[0-9 ]{8,15}$", message = "El teléfono debe tener entre 8 y 15 dígitos.") String telefono, // Vacio, o 8 a 15 digitos (con + opcional).
        @Size(max = 200, message = "La dirección es demasiado larga.") String direccion, // Direccion opcional.
        String passwordActual, // Contraseña actual (solo si se quiere cambiar).
        @Size(max = 72, message = "La contraseña es demasiado larga.") String passwordNueva) { // Contraseña nueva (opcional; BCrypt admite hasta 72 bytes).
} // Fin del record.
