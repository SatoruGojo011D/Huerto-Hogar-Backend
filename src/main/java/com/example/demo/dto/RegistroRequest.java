package com.example.demo.dto; // Paquete de los DTO.

import jakarta.validation.constraints.Email; // Validacion: formato de correo.
import jakarta.validation.constraints.NotBlank; // Validacion: no vacio.
import jakarta.validation.constraints.Pattern; // Validacion: expresion regular.
import jakarta.validation.constraints.Size; // Validacion: largo.

// Registro publico de clientes (pagina /registro del frontend).
public record RegistroRequest( // JSON de POST /api/auth/registro.
        @NotBlank(message = "El nombre es obligatorio.") // Nombre obligatorio...
        @Size(min = 3, max = 100, message = "El nombre debe tener entre 3 y 100 caracteres.") String nombre, // ...de 3 a 100 caracteres.
        @NotBlank(message = "El correo es obligatorio.") // Correo obligatorio...
        @Email(message = "El correo no es válido.") // ...con formato valido...
        @Size(max = 120, message = "El correo es demasiado largo.") String correo, // ...hasta 120 caracteres.
        @NotBlank(message = "La contraseña es obligatoria.") // Contraseña obligatoria...
        @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres.") // ...de 8 a 72 caracteres...
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "La contraseña debe incluir letras y números.") String password, // ...con al menos una letra y un numero.
        @Pattern(regexp = "^$|^\\+?[0-9 ]{8,15}$", message = "El teléfono debe tener entre 8 y 15 dígitos.") String telefono, // Telefono opcional.
        @Size(max = 200, message = "La dirección es demasiado larga.") String direccion) { // Direccion opcional.
} // Fin del record.
