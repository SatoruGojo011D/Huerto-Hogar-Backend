package com.example.demo.model; // Paquete de las entidades y tipos del dominio.

// Roles de los usuarios del backend.
// ADMIN: administra el catalogo, las categorias, los pedidos y los usuarios.
// USER: cliente de la tienda; puede comprar, ver sus pedidos y editar su perfil.
public enum Rol { // enum = lista cerrada de valores posibles.
    ADMIN, // Administrador: en Spring Security se convierte en la autoridad "ROLE_ADMIN".
    USER // Cliente: se convierte en "ROLE_USER".
} // Fin del enum.
