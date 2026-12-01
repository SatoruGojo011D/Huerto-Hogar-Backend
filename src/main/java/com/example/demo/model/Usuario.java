package com.example.demo.model; // Paquete de las entidades.

import jakarta.persistence.*; // Anotaciones JPA.

import java.time.LocalDateTime; // Tipo de fecha y hora sin zona horaria.

// Usuario del sistema (administrador o cliente). Se guarda en la tabla "usuario".
@Entity // Esta clase es una tabla de MySQL.
public class Usuario { // Inicio de la entidad.

    @Id // Clave primaria.
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Id autoincremental.
    private Long id; // Identificador unico del usuario.

    // Identificador de inicio de sesion. Para los clientes registrados es su correo.
    @Column(unique = true, nullable = false) // Unico y obligatorio.
    private String username; // Por ejemplo "admin" o "cliente@gmail.com".

    // BCrypt genera 60 caracteres; 100 deja margen.
    @Column(nullable = false, length = 100) // Obligatoria.
    private String password; // Contraseña ENCRIPTADA con BCrypt (nunca en texto plano).

    // Se guarda como texto ("ADMIN" o "USER") en la columna rol.
    @Enumerated(EnumType.STRING) // Guarda el nombre del enum, no su posicion numerica.
    @Column(nullable = false, length = 20) // Obligatoria.
    private Rol rol = Rol.USER; // Por defecto, todo usuario nuevo es cliente.

    @Column(length = 100) // Hasta 100 caracteres.
    private String nombre; // Nombre completo de la persona.

    // Tambien sirve para iniciar sesion. Se guarda en minusculas.
    @Column(unique = true, length = 120) // No se puede repetir entre usuarios.
    private String correo; // Correo electronico.

    @Column(length = 20) // Hasta 20 caracteres.
    private String telefono; // Telefono de contacto (opcional).

    @Column(length = 200) // Hasta 200 caracteres.
    private String direccion; // Direccion de despacho (opcional).

    private LocalDateTime fechaRegistro; // Momento en que se creo la cuenta.

    @PrePersist // JPA ejecuta este metodo justo antes de insertar el registro por primera vez.
    void alCrear() { // Metodo de ciclo de vida.
        if (fechaRegistro == null) fechaRegistro = LocalDateTime.now(); // Si no tiene fecha, pone la fecha actual.
    } // Fin de alCrear.

    public Long getId() { return id; } // Devuelve el id.
    public void setId(Long id) { this.id = id; } // Cambia el id.
    public String getUsername() { return username; } // Devuelve el usuario de login.
    public void setUsername(String username) { this.username = username; } // Cambia el usuario de login.
    public String getPassword() { return password; } // Devuelve el hash BCrypt.
    public void setPassword(String password) { this.password = password; } // Cambia el hash (se debe pasar ya encriptado).
    public Rol getRol() { return rol; } // Devuelve el rol.
    public void setRol(Rol rol) { this.rol = rol; } // Cambia el rol.
    public String getNombre() { return nombre; } // Devuelve el nombre.
    public void setNombre(String nombre) { this.nombre = nombre; } // Cambia el nombre.
    public String getCorreo() { return correo; } // Devuelve el correo.
    public void setCorreo(String correo) { this.correo = correo; } // Cambia el correo.
    public String getTelefono() { return telefono; } // Devuelve el telefono.
    public void setTelefono(String telefono) { this.telefono = telefono; } // Cambia el telefono.
    public String getDireccion() { return direccion; } // Devuelve la direccion.
    public void setDireccion(String direccion) { this.direccion = direccion; } // Cambia la direccion.
    public LocalDateTime getFechaRegistro() { return fechaRegistro; } // Devuelve la fecha de registro.
    public void setFechaRegistro(LocalDateTime fechaRegistro) { this.fechaRegistro = fechaRegistro; } // Cambia la fecha de registro.
} // Fin de la entidad.
