package com.example.demo.repository; // Paquete de los repositorios.

import com.example.demo.model.Usuario; // Entidad que maneja este repositorio.
import org.springframework.data.jpa.repository.JpaRepository; // CRUD automatico.

import java.util.Optional; // Resultado que puede existir o no.

public interface UsuarioRepository extends JpaRepository<Usuario, Long> { // Repositorio de usuarios.
    Optional<Usuario> findByUsername(String username); // Busca por usuario exacto.

    Optional<Usuario> findByUsernameIgnoreCase(String username); // Busca por usuario sin importar mayusculas.

    Optional<Usuario> findByCorreoIgnoreCase(String correo); // Busca por correo sin importar mayusculas.

    boolean existsByUsernameIgnoreCase(String username); // true si el usuario ya existe.

    boolean existsByCorreoIgnoreCase(String correo); // true si el correo ya esta registrado.

    // Se usa en el login: acepta el usuario ("admin") o el correo.
    default Optional<Usuario> buscarPorUsuarioOCorreo(String login) { // Metodo propio (default) dentro de la interfaz.
        return findByUsernameIgnoreCase(login).or(() -> findByCorreoIgnoreCase(login)); // Primero por usuario; si no lo encuentra, por correo.
    } // Fin de buscarPorUsuarioOCorreo.
} // Fin del repositorio.
