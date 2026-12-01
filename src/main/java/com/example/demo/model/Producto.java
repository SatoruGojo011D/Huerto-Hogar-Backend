package com.example.demo.model; // Paquete de las entidades.

import jakarta.persistence.*; // Anotaciones JPA: @Entity, @Id, @Column, etc.

// Producto del catalogo de la tienda. Se guarda en la tabla "producto".
// El controlador lo devuelve tal cual como JSON (GET /api/productos).
@Entity // Esta clase es una tabla de MySQL.
public class Producto { // Inicio de la entidad.

    @Id // Clave primaria.
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Id autoincremental generado por MySQL.
    private Long id; // Identificador unico del producto.

    @Column(nullable = false) // Columna obligatoria (NOT NULL).
    private String nombre; // Nombre del producto, por ejemplo "Manzanas Fuji".

    @Column(length = 500) // Hasta 500 caracteres.
    private String descripcion; // Descripcion que se muestra en el detalle del producto.

    private String categoria; // Nombre de la categoria a la que pertenece (texto, no una relacion).

    @Column(nullable = false) // Columna obligatoria.
    private Double precio; // Precio normal en pesos chilenos.

    // Porcentaje de descuento (0 a 90).
    private Integer descuento; // 0 significa que no esta en oferta.

    private Integer stock; // Unidades disponibles; baja con cada compra.

    // Unidad de venta: "kg", "frasco 500 g", "botella 1 L", etc.
    private String unidad; // Texto que acompaña al precio ("$1.200 / kg").

    private String origen; // Lugar de procedencia, por ejemplo "Valle del Maule".

    @Column(length = 500) // Hasta 500 caracteres.
    private String practicas; // Practicas de cultivo o produccion.

    @Column(length = 500) // Hasta 500 caracteres.
    private String impacto; // Impacto ambiental del producto.

    // Ruta de la imagen en el frontend, por ejemplo "img/manzanas-fuji.png".
    private String imagenUrl; // El frontend la convierte en la imagen real.

    public Long getId() { return id; } // Devuelve el id.
    public void setId(Long id) { this.id = id; } // Cambia el id.
    public String getNombre() { return nombre; } // Devuelve el nombre.
    public void setNombre(String nombre) { this.nombre = nombre; } // Cambia el nombre.
    public String getDescripcion() { return descripcion; } // Devuelve la descripcion.
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; } // Cambia la descripcion.
    public String getCategoria() { return categoria; } // Devuelve la categoria.
    public void setCategoria(String categoria) { this.categoria = categoria; } // Cambia la categoria.
    public Double getPrecio() { return precio; } // Devuelve el precio.
    public void setPrecio(Double precio) { this.precio = precio; } // Cambia el precio.
    public Integer getDescuento() { return descuento; } // Devuelve el descuento.
    public void setDescuento(Integer descuento) { this.descuento = descuento; } // Cambia el descuento.
    public Integer getStock() { return stock; } // Devuelve el stock.
    public void setStock(Integer stock) { this.stock = stock; } // Cambia el stock.
    public String getUnidad() { return unidad; } // Devuelve la unidad.
    public void setUnidad(String unidad) { this.unidad = unidad; } // Cambia la unidad.
    public String getOrigen() { return origen; } // Devuelve el origen.
    public void setOrigen(String origen) { this.origen = origen; } // Cambia el origen.
    public String getPracticas() { return practicas; } // Devuelve las practicas.
    public void setPracticas(String practicas) { this.practicas = practicas; } // Cambia las practicas.
    public String getImpacto() { return impacto; } // Devuelve el impacto.
    public void setImpacto(String impacto) { this.impacto = impacto; } // Cambia el impacto.
    public String getImagenUrl() { return imagenUrl; } // Devuelve la ruta de la imagen.
    public void setImagenUrl(String imagenUrl) { this.imagenUrl = imagenUrl; } // Cambia la ruta de la imagen.
} // Fin de la entidad.
