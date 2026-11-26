package com.example.demo.config;

import com.example.demo.model.Rol;
import com.example.demo.model.Usuario;
import com.example.demo.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Crea las cuentas de demostracion solo si todavia no existen.
// No borra nada: los usuarios registrados desde la tienda se conservan entre reinicios.
@Component
@Order(2)
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        asegurarUsuario("admin", "admin123", Rol.ADMIN, "Administrador HuertoHogar", "admin@gmail.com", "987654321", "Sede Central");
        asegurarUsuario("cliente@gmail.com", "cliente123", Rol.USER, "Juan Pérez", "cliente@gmail.com", "912345678", "Av. Las Flores 123");
        log.info("Cuentas de demostración disponibles: admin / admin123 (ADMIN) y cliente@gmail.com / cliente123 (USER)");
    }

    private void asegurarUsuario(String username, String password, Rol rol, String nombre, String correo, String telefono, String direccion) {
        Usuario usuario = usuarioRepository.findByUsername(username).orElse(null);
        if (usuario == null) {
            if (usuarioRepository.existsByCorreoIgnoreCase(correo)) return;
            usuario = new Usuario();
            usuario.setUsername(username);
            usuario.setPassword(passwordEncoder.encode(password));
            usuario.setRol(rol);
        }
        // Completa los datos de perfil de cuentas creadas por versiones anteriores (que solo tenian usuario y clave).
        if (usuario.getNombre() == null) usuario.setNombre(nombre);
        if (usuario.getCorreo() == null && !usuarioRepository.existsByCorreoIgnoreCase(correo)) usuario.setCorreo(correo);
        if (usuario.getTelefono() == null) usuario.setTelefono(telefono);
        if (usuario.getDireccion() == null) usuario.setDireccion(direccion);
        usuarioRepository.save(usuario);
    }
}
