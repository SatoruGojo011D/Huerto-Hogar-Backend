package com.example.demo.security; // Paquete de seguridad.

import com.example.demo.model.Usuario; // Entidad usuario.
import com.example.demo.repository.UsuarioRepository; // Acceso a la tabla usuario.
import org.springframework.security.core.authority.SimpleGrantedAuthority; // Representa un permiso/rol ("ROLE_ADMIN").
import org.springframework.security.core.userdetails.User; // Implementacion de UserDetails que trae Spring.
import org.springframework.security.core.userdetails.UserDetails; // Datos del usuario que entiende Spring Security.
import org.springframework.security.core.userdetails.UserDetailsService; // Interfaz que Spring usa para buscar usuarios.
import org.springframework.security.core.userdetails.UsernameNotFoundException; // Error cuando el usuario no existe.
import org.springframework.stereotype.Service; // Marca la clase como servicio de Spring.

import java.util.List; // Lista de roles.

// Le dice a Spring Security como encontrar un usuario en MySQL durante el login.
@Service // Spring crea una sola instancia y la inyecta donde se necesite (SecurityConfig).
public class CustomUserDetailsService implements UserDetailsService { // Implementa la interfaz de Spring.

    private final UsuarioRepository usuarioRepository; // Repositorio para buscar usuarios.

    public CustomUserDetailsService(UsuarioRepository usuarioRepository) { // Spring inyecta el repositorio.
        this.usuarioRepository = usuarioRepository; // Lo guarda en el campo.
    } // Fin del constructor.

    // Acepta el nombre de usuario ("admin") o el correo ("cliente@gmail.com").
    @Override // Sobrescribe el metodo de la interfaz.
    public UserDetails loadUserByUsername(String login) throws UsernameNotFoundException { // Spring lo llama con lo que se escribio en el login.
        Usuario usuario = usuarioRepository.buscarPorUsuarioOCorreo(login == null ? "" : login.trim()) // Busca por usuario o correo (sin espacios).
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado")); // Si no existe, lanza el error.
        // Spring Security reconoce los roles con el prefijo "ROLE_" (ROLE_ADMIN, ROLE_USER).
        return new User(usuario.getUsername(), usuario.getPassword(), // Usuario y hash BCrypt (Spring compara la clave).
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name()))); // Rol del usuario con el prefijo.
    } // Fin de loadUserByUsername.
} // Fin de la clase.
