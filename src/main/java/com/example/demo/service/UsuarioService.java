package com.example.demo.service; // Paquete de los servicios.

import com.example.demo.dto.PerfilRequest; // Edicion del perfil propio.
import com.example.demo.dto.RegistroRequest; // Registro publico.
import com.example.demo.dto.UsuarioAdminRequest; // Crear/editar desde el panel.
import com.example.demo.dto.UsuarioResponse; // Perfil (salida).
import com.example.demo.exception.ApiException; // Errores con codigo HTTP.
import com.example.demo.model.Rol; // Enum de roles.
import com.example.demo.model.Usuario; // Entidad usuario.
import com.example.demo.repository.PedidoRepository; // Tabla pedido.
import com.example.demo.repository.UsuarioRepository; // Tabla usuario.
import org.springframework.security.crypto.password.PasswordEncoder; // Encriptador BCrypt.
import org.springframework.stereotype.Service; // Marca la clase como servicio.
import org.springframework.transaction.annotation.Transactional; // Transacciones.

import java.util.List; // Lista.
import java.util.Locale; // Configuracion regional (para minusculas).

// Reglas de negocio de los usuarios: registro, perfil propio y administracion desde el panel.
@Service // Spring crea una instancia y la inyecta.
public class UsuarioService { // Inicio del servicio.

    private final UsuarioRepository usuarioRepository; // Repositorio de usuarios.
    private final PedidoRepository pedidoRepository; // Repositorio de pedidos.
    private final PasswordEncoder passwordEncoder; // Encriptador de contraseñas.

    public UsuarioService(UsuarioRepository usuarioRepository, PedidoRepository pedidoRepository, PasswordEncoder passwordEncoder) { // Spring inyecta las dependencias.
        this.usuarioRepository = usuarioRepository; // Guarda el repositorio de usuarios.
        this.pedidoRepository = pedidoRepository; // Guarda el repositorio de pedidos.
        this.passwordEncoder = passwordEncoder; // Guarda el encriptador.
    } // Fin del constructor.

    // Registro publico: siempre crea un cliente (rol USER). El correo pasa a ser su usuario de login.
    @Transactional // Escritura.
    public UsuarioResponse registrar(RegistroRequest datos) { // Recibe los datos del registro.
        String correo = normalizarCorreo(datos.correo()); // Correo en minusculas y sin espacios.
        validarCorreoLibre(correo, null); // 409 si el correo ya existe.
        Usuario u = new Usuario(); // Usuario nuevo.
        u.setUsername(correo); // El correo es el usuario de login.
        u.setCorreo(correo); // Correo.
        u.setNombre(datos.nombre().trim()); // Nombre.
        u.setTelefono(limpiar(datos.telefono())); // Telefono (o null).
        u.setDireccion(limpiar(datos.direccion())); // Direccion (o null).
        u.setPassword(passwordEncoder.encode(datos.password())); // Contraseña encriptada con BCrypt.
        u.setRol(Rol.USER); // Siempre cliente: nadie puede registrarse como ADMIN.
        return UsuarioResponse.de(usuarioRepository.save(u)); // INSERT y devuelve el perfil.
    } // Fin de registrar.

    @Transactional(readOnly = true) // Solo lectura.
    public Usuario buscarPorUsername(String username) { // Busca un usuario por su usuario de login.
        return usuarioRepository.findByUsername(username) // Lo busca...
                .orElseThrow(() -> ApiException.noEncontrado("Usuario no encontrado.")); // ...o 404.
    } // Fin de buscarPorUsername.

    @Transactional(readOnly = true) // Solo lectura.
    public UsuarioResponse perfil(String username) { // Perfil del usuario del token.
        return UsuarioResponse.de(buscarPorUsername(username)); // Lo convierte a DTO (sin contraseña).
    } // Fin de perfil.

    @Transactional // Escritura.
    public UsuarioResponse actualizarPerfil(String username, PerfilRequest datos) { // Edita el perfil propio.
        Usuario u = buscarPorUsername(username); // Usuario del token.
        String correo = normalizarCorreo(datos.correo()); // Correo normalizado.
        validarCorreoLibre(correo, u.getId()); // 409 si otro usuario ya lo usa.

        String nueva = limpiar(datos.passwordNueva()); // Contraseña nueva (o null).
        if (nueva != null) { // Si quiere cambiar la contraseña...
            if (datos.passwordActual() == null || !passwordEncoder.matches(datos.passwordActual(), u.getPassword())) { // ...la actual debe coincidir...
                throw ApiException.datosInvalidos("La contraseña actual no coincide."); // ...si no, 400.
            } // Fin del if.
            validarPassword(nueva); // Revisa largo, letras y numeros.
            u.setPassword(passwordEncoder.encode(nueva)); // Guarda la nueva encriptada.
        } // Fin del if.
        u.setNombre(datos.nombre().trim()); // Nombre.
        u.setCorreo(correo); // Correo.
        u.setTelefono(limpiar(datos.telefono())); // Telefono.
        u.setDireccion(limpiar(datos.direccion())); // Direccion.
        return UsuarioResponse.de(u); // JPA guarda al terminar la transaccion.
    } // Fin de actualizarPerfil.

    // ---- Administracion (solo ADMIN) ----

    @Transactional(readOnly = true) // Solo lectura.
    public List<UsuarioResponse> listar() { // Todos los usuarios.
        return usuarioRepository.findAll().stream().map(UsuarioResponse::de).toList(); // Convertidos a DTO.
    } // Fin de listar.

    @Transactional(readOnly = true) // Solo lectura.
    public UsuarioResponse obtener(Long id) { // Un usuario por id.
        return UsuarioResponse.de(buscar(id)); // O 404.
    } // Fin de obtener.

    @Transactional // Escritura.
    public UsuarioResponse crear(UsuarioAdminRequest datos) { // Crea un usuario con cualquier rol.
        String correo = normalizarCorreo(datos.correo()); // Correo normalizado.
        validarCorreoLibre(correo, null); // 409 si ya existe.
        String password = limpiar(datos.password()); // Contraseña (o null).
        if (password == null) throw ApiException.datosInvalidos("La contraseña es obligatoria."); // Al crear es obligatoria.
        validarPassword(password); // Revisa largo, letras y numeros.
        Usuario u = new Usuario(); // Usuario nuevo.
        u.setUsername(correo); // El correo es el usuario de login.
        u.setPassword(passwordEncoder.encode(password)); // Contraseña encriptada.
        aplicarDatosAdmin(u, datos, correo); // Nombre, correo, telefono, direccion y rol.
        return UsuarioResponse.de(usuarioRepository.save(u)); // INSERT y devuelve el DTO.
    } // Fin de crear.

    @Transactional // Escritura.
    public UsuarioResponse actualizar(Long id, UsuarioAdminRequest datos, String usernameActual) { // Edita un usuario.
        Usuario u = buscar(id); // Lo busca (404 si no existe).
        String correo = normalizarCorreo(datos.correo()); // Correo normalizado.
        validarCorreoLibre(correo, id); // 409 si otro usuario lo usa.
        if (u.getUsername().equals(usernameActual) && datos.rol() != u.getRol()) { // Si el admin intenta cambiarse su propio rol...
            throw ApiException.conflicto("No puedes cambiar tu propio rol mientras tu sesión está activa."); // ...409.
        } // Fin del if.
        String password = limpiar(datos.password()); // Contraseña (o null).
        if (password != null) { // Solo si se envio una nueva...
            validarPassword(password); // ...se valida...
            u.setPassword(passwordEncoder.encode(password)); // ...y se guarda encriptada.
        } // Fin del if.
        aplicarDatosAdmin(u, datos, correo); // Copia el resto de los datos.
        return UsuarioResponse.de(u); // JPA guarda al terminar.
    } // Fin de actualizar.

    @Transactional // Escritura (todo o nada).
    public void eliminar(Long id, String usernameActual) { // Elimina un usuario.
        Usuario u = buscar(id); // Lo busca (404 si no existe).
        if (u.getUsername().equals(usernameActual)) { // Si el admin intenta borrarse a si mismo...
            throw ApiException.conflicto("No puedes eliminar la cuenta con la que iniciaste sesión."); // ...409.
        } // Fin del if.
        // Los pedidos del usuario se conservan para los reportes, pero quedan sin cuenta asociada.
        pedidoRepository.desvincularUsuario(id); // UPDATE pedido SET usuario_id = NULL.
        usuarioRepository.delete(u); // DELETE del usuario.
    } // Fin de eliminar.

    private void aplicarDatosAdmin(Usuario u, UsuarioAdminRequest datos, String correo) { // Copia los datos del panel al usuario.
        u.setNombre(datos.nombre().trim()); // Nombre.
        u.setCorreo(correo); // Correo.
        u.setTelefono(limpiar(datos.telefono())); // Telefono.
        u.setDireccion(limpiar(datos.direccion())); // Direccion.
        u.setRol(datos.rol()); // Rol.
    } // Fin de aplicarDatosAdmin.

    private Usuario buscar(Long id) { // Busca un usuario por id.
        return usuarioRepository.findById(id).orElseThrow(() -> ApiException.noEncontrado("Usuario no encontrado.")); // O 404.
    } // Fin de buscar.

    private void validarCorreoLibre(String correo, Long idPropio) { // Comprueba que el correo no lo use otra cuenta.
        usuarioRepository.findByCorreoIgnoreCase(correo) // Busca por correo...
                .or(() -> usuarioRepository.findByUsernameIgnoreCase(correo)) // ...o por usuario igual al correo...
                .filter(otro -> !otro.getId().equals(idPropio)) // ...ignorando al propio usuario...
                .ifPresent(otro -> { throw ApiException.conflicto("Este correo ya se encuentra registrado."); }); // ...si existe otro, 409.
    } // Fin de validarCorreoLibre.

    private static void validarPassword(String password) { // Reglas de contraseña.
        if (password.length() < 8 || !password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) { // Minimo 8, con letra y numero.
            throw ApiException.datosInvalidos("La contraseña debe tener al menos 8 caracteres e incluir letras y números."); // Si no cumple, 400.
        } // Fin del if.
    } // Fin de validarPassword.

    private static String normalizarCorreo(String correo) { // Normaliza el correo.
        return correo.trim().toLowerCase(Locale.ROOT); // Sin espacios y en minusculas.
    } // Fin de normalizarCorreo.

    private static String limpiar(String valor) { // Normaliza textos opcionales.
        if (valor == null) return null; // null sigue siendo null.
        String v = valor.trim(); // Quita espacios.
        return v.isEmpty() ? null : v; // Vacio -> null.
    } // Fin de limpiar.
} // Fin del servicio.
