package com.example.demo.dto;

import com.example.demo.model.Usuario;

import java.time.LocalDateTime;

// Datos publicos de un usuario. Nunca incluye la contraseña.
public record UsuarioResponse(
        Long id,
        String username,
        String nombre,
        String correo,
        String telefono,
        String direccion,
        String rol,
        LocalDateTime fechaRegistro) {

    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getUsername(), u.getNombre(), u.getCorreo(), u.getTelefono(),
                u.getDireccion(), u.getRol().name(), u.getFechaRegistro());
    }
}
