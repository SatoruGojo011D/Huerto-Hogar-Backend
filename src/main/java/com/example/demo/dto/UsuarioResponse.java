package com.example.demo.dto; // Paquete de los DTO.

import com.example.demo.model.Usuario; // Entidad usuario (para convertirla).

import java.time.LocalDateTime; // Fecha y hora.

// Datos publicos de un usuario. Nunca incluye la contraseña.
public record UsuarioResponse( // JSON con el perfil de un usuario.
        Long id, // Id del usuario.
        String username, // Usuario de login.
        String nombre, // Nombre completo.
        String correo, // Correo.
        String telefono, // Telefono.
        String direccion, // Direccion.
        String rol, // "ADMIN" o "USER".
        LocalDateTime fechaRegistro) { // Fecha de creacion de la cuenta.

    public static UsuarioResponse de(Usuario u) { // Convierte una entidad Usuario en este DTO.
        return new UsuarioResponse(u.getId(), u.getUsername(), u.getNombre(), u.getCorreo(), u.getTelefono(), // Copia los datos...
                u.getDireccion(), u.getRol().name(), u.getFechaRegistro()); // ...sin la contraseña.
    } // Fin de de().
} // Fin del record.
