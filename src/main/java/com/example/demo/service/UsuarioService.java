package com.example.demo.service;

import com.example.demo.dto.PerfilRequest;
import com.example.demo.dto.RegistroRequest;
import com.example.demo.dto.UsuarioAdminRequest;
import com.example.demo.dto.UsuarioResponse;
import com.example.demo.exception.ApiException;
import com.example.demo.model.Rol;
import com.example.demo.model.Usuario;
import com.example.demo.repository.PedidoRepository;
import com.example.demo.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

// Reglas de negocio de los usuarios: registro, perfil propio y administracion desde el panel.
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PedidoRepository pedidoRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PedidoRepository pedidoRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.pedidoRepository = pedidoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Registro publico: siempre crea un cliente (rol USER). El correo pasa a ser su usuario de login.
    @Transactional
    public UsuarioResponse registrar(RegistroRequest datos) {
        String correo = normalizarCorreo(datos.correo());
        validarCorreoLibre(correo, null);
        Usuario u = new Usuario();
        u.setUsername(correo);
        u.setCorreo(correo);
        u.setNombre(datos.nombre().trim());
        u.setTelefono(limpiar(datos.telefono()));
        u.setDireccion(limpiar(datos.direccion()));
        u.setPassword(passwordEncoder.encode(datos.password()));
        u.setRol(Rol.USER);
        return UsuarioResponse.de(usuarioRepository.save(u));
    }

    @Transactional(readOnly = true)
    public Usuario buscarPorUsername(String username) {
        return usuarioRepository.findByUsername(username)
                .orElseThrow(() -> ApiException.noEncontrado("Usuario no encontrado."));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse perfil(String username) {
        return UsuarioResponse.de(buscarPorUsername(username));
    }

    @Transactional
    public UsuarioResponse actualizarPerfil(String username, PerfilRequest datos) {
        Usuario u = buscarPorUsername(username);
        String correo = normalizarCorreo(datos.correo());
        validarCorreoLibre(correo, u.getId());

        String nueva = limpiar(datos.passwordNueva());
        if (nueva != null) {
            if (datos.passwordActual() == null || !passwordEncoder.matches(datos.passwordActual(), u.getPassword())) {
                throw ApiException.datosInvalidos("La contraseña actual no coincide.");
            }
            validarPassword(nueva);
            u.setPassword(passwordEncoder.encode(nueva));
        }
        u.setNombre(datos.nombre().trim());
        u.setCorreo(correo);
        u.setTelefono(limpiar(datos.telefono()));
        u.setDireccion(limpiar(datos.direccion()));
        return UsuarioResponse.de(u);
    }

    // ---- Administracion (solo ADMIN) ----

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll().stream().map(UsuarioResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtener(Long id) {
        return UsuarioResponse.de(buscar(id));
    }

    @Transactional
    public UsuarioResponse crear(UsuarioAdminRequest datos) {
        String correo = normalizarCorreo(datos.correo());
        validarCorreoLibre(correo, null);
        String password = limpiar(datos.password());
        if (password == null) throw ApiException.datosInvalidos("La contraseña es obligatoria.");
        validarPassword(password);
        Usuario u = new Usuario();
        u.setUsername(correo);
        u.setPassword(passwordEncoder.encode(password));
        aplicarDatosAdmin(u, datos, correo);
        return UsuarioResponse.de(usuarioRepository.save(u));
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioAdminRequest datos, String usernameActual) {
        Usuario u = buscar(id);
        String correo = normalizarCorreo(datos.correo());
        validarCorreoLibre(correo, id);
        if (u.getUsername().equals(usernameActual) && datos.rol() != u.getRol()) {
            throw ApiException.conflicto("No puedes cambiar tu propio rol mientras tu sesión está activa.");
        }
        String password = limpiar(datos.password());
        if (password != null) {
            validarPassword(password);
            u.setPassword(passwordEncoder.encode(password));
        }
        aplicarDatosAdmin(u, datos, correo);
        return UsuarioResponse.de(u);
    }

    @Transactional
    public void eliminar(Long id, String usernameActual) {
        Usuario u = buscar(id);
        if (u.getUsername().equals(usernameActual)) {
            throw ApiException.conflicto("No puedes eliminar la cuenta con la que iniciaste sesión.");
        }
        // Los pedidos del usuario se conservan para los reportes, pero quedan sin cuenta asociada.
        pedidoRepository.desvincularUsuario(id);
        usuarioRepository.delete(u);
    }

    private void aplicarDatosAdmin(Usuario u, UsuarioAdminRequest datos, String correo) {
        u.setNombre(datos.nombre().trim());
        u.setCorreo(correo);
        u.setTelefono(limpiar(datos.telefono()));
        u.setDireccion(limpiar(datos.direccion()));
        u.setRol(datos.rol());
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id).orElseThrow(() -> ApiException.noEncontrado("Usuario no encontrado."));
    }

    private void validarCorreoLibre(String correo, Long idPropio) {
        usuarioRepository.findByCorreoIgnoreCase(correo)
                .or(() -> usuarioRepository.findByUsernameIgnoreCase(correo))
                .filter(otro -> !otro.getId().equals(idPropio))
                .ifPresent(otro -> { throw ApiException.conflicto("Este correo ya se encuentra registrado."); });
    }

    private static void validarPassword(String password) {
        if (password.length() < 8 || !password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            throw ApiException.datosInvalidos("La contraseña debe tener al menos 8 caracteres e incluir letras y números.");
        }
    }

    private static String normalizarCorreo(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private static String limpiar(String valor) {
        if (valor == null) return null;
        String v = valor.trim();
        return v.isEmpty() ? null : v;
    }
}
