package com.example.demo.repository;

import com.example.demo.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByUsername(String username);

    Optional<Usuario> findByUsernameIgnoreCase(String username);

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByCorreoIgnoreCase(String correo);

    // Se usa en el login: acepta el usuario ("admin") o el correo.
    default Optional<Usuario> buscarPorUsuarioOCorreo(String login) {
        return findByUsernameIgnoreCase(login).or(() -> findByCorreoIgnoreCase(login));
    }
}
