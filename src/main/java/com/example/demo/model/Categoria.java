package com.example.demo.model;

import jakarta.persistence.*;

// Categoria del catalogo ("Frutas Frescas", "Verduras Organicas"...).
// Cada producto guarda el nombre de su categoria; al renombrar una categoria se actualizan sus productos.
@Entity
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 60)
    private String nombre;

    @Column(length = 300)
    private String descripcion;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
}
