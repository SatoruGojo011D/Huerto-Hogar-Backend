package com.example.demo.model; // Paquete de las entidades (tablas de la base de datos).

import jakarta.persistence.*; // Anotaciones JPA: @Entity, @Id, @Column, etc.

// Categoria del catalogo ("Frutas Frescas", "Verduras Organicas"...).
// Cada producto guarda el nombre de su categoria; al renombrar una categoria se actualizan sus productos.
@Entity // Indica a JPA/Hibernate que esta clase es una tabla ("categoria") en MySQL.
public class Categoria { // Inicio de la entidad.

    @Id // Esta columna es la clave primaria.
    @GeneratedValue(strategy = GenerationType.IDENTITY) // MySQL genera el id automaticamente (AUTO_INCREMENT).
    private Long id; // Identificador unico de la categoria.

    @Column(unique = true, nullable = false, length = 60) // No se repite, es obligatoria y tiene hasta 60 caracteres.
    private String nombre; // Nombre visible de la categoria.

    @Column(length = 300) // Columna opcional de hasta 300 caracteres.
    private String descripcion; // Texto descriptivo de la categoria.

    public Long getId() { return id; } // Devuelve el id.
    public void setId(Long id) { this.id = id; } // Cambia el id.
    public String getNombre() { return nombre; } // Devuelve el nombre.
    public void setNombre(String nombre) { this.nombre = nombre; } // Cambia el nombre.
    public String getDescripcion() { return descripcion; } // Devuelve la descripcion.
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; } // Cambia la descripcion.
} // Fin de la entidad.
