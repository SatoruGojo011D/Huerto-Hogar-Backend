package com.example.demo.config; // Paquete de configuracion y datos iniciales.

import com.example.demo.model.Rol; // Enum de roles.
import com.example.demo.model.Usuario; // Entidad usuario.
import com.example.demo.repository.UsuarioRepository; // Acceso a la tabla usuario.
import org.slf4j.Logger; // Para escribir en la consola.
import org.slf4j.LoggerFactory; // Crea el Logger.
import org.springframework.boot.CommandLineRunner; // Interfaz: su metodo run() se ejecuta al terminar de arrancar.
import org.springframework.core.annotation.Order; // Define el orden entre varios CommandLineRunner.
import org.springframework.security.crypto.password.PasswordEncoder; // Encriptador BCrypt.
import org.springframework.stereotype.Component; // Marca la clase como componente de Spring.

// Crea las cuentas de demostracion solo si todavia no existen.
// No borra nada: los usuarios registrados desde la tienda se conservan entre reinicios.
@Component // Spring la detecta y la ejecuta al arrancar.
@Order(2) // Se ejecuta despues de ProductoInitializer (Order 1).
public class DataInitializer implements CommandLineRunner { // Inicio de la clase.

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class); // Logger de esta clase.

    private final UsuarioRepository usuarioRepository; // Repositorio de usuarios.
    private final PasswordEncoder passwordEncoder; // Para encriptar las contraseñas iniciales.

    public DataInitializer(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) { // Spring inyecta las dependencias.
        this.usuarioRepository = usuarioRepository; // Guarda el repositorio.
        this.passwordEncoder = passwordEncoder; // Guarda el encriptador.
    } // Fin del constructor.

    @Override // Implementa CommandLineRunner.
    public void run(String... args) { // Se ejecuta una vez al arrancar el backend.
        asegurarUsuario("admin", "admin123", Rol.ADMIN, "Administrador HuertoHogar", "admin@gmail.com", "987654321", "Sede Central"); // Cuenta administradora.
        asegurarUsuario("cliente@gmail.com", "cliente123", Rol.USER, "Juan Pérez", "cliente@gmail.com", "912345678", "Av. Las Flores 123"); // Cuenta de cliente.
        log.info("Cuentas de demostración disponibles: admin / admin123 (ADMIN) y cliente@gmail.com / cliente123 (USER)"); // Aviso en la consola.
    } // Fin de run.

    private void asegurarUsuario(String username, String password, Rol rol, String nombre, String correo, String telefono, String direccion) { // Crea o completa una cuenta.
        Usuario usuario = usuarioRepository.findByUsername(username).orElse(null); // Busca la cuenta; null si no existe.
        if (usuario == null) { // Si no existe...
            if (usuarioRepository.existsByCorreoIgnoreCase(correo)) return; // ...y el correo ya lo usa otra cuenta, no hace nada.
            usuario = new Usuario(); // Crea una cuenta nueva.
            usuario.setUsername(username); // Usuario de login.
            usuario.setPassword(passwordEncoder.encode(password)); // Contraseña encriptada con BCrypt.
            usuario.setRol(rol); // Rol ADMIN o USER.
        } // Fin del if.
        // Completa los datos de perfil de cuentas creadas por versiones anteriores (que solo tenian usuario y clave).
        if (usuario.getNombre() == null) usuario.setNombre(nombre); // Pone el nombre si falta.
        if (usuario.getCorreo() == null && !usuarioRepository.existsByCorreoIgnoreCase(correo)) usuario.setCorreo(correo); // Pone el correo si falta y esta libre.
        if (usuario.getTelefono() == null) usuario.setTelefono(telefono); // Pone el telefono si falta.
        if (usuario.getDireccion() == null) usuario.setDireccion(direccion); // Pone la direccion si falta.
        usuarioRepository.save(usuario); // Guarda (INSERT si es nueva, UPDATE si ya existia).
    } // Fin de asegurarUsuario.
} // Fin de la clase.
