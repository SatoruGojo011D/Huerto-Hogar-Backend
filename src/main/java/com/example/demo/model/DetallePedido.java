package com.example.demo.model; // Paquete de las entidades.

import jakarta.persistence.*; // Anotaciones JPA.

// Linea de un pedido. Guarda una copia del nombre y del precio del producto al momento de la compra,
// asi la boleta no cambia si despues se edita o elimina el producto.
@Entity // Tabla "detalle_pedido" en MySQL.
public class DetallePedido { // Inicio de la entidad.

    @Id // Clave primaria.
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Id autoincremental.
    private Long id; // Identificador de la linea.

    @ManyToOne(fetch = FetchType.LAZY, optional = false) // Muchas lineas pertenecen a un pedido; se carga solo si se usa.
    @JoinColumn(name = "pedido_id") // Columna de clave foranea hacia la tabla pedido.
    private Pedido pedido; // Pedido al que pertenece esta linea.

    @Column(nullable = false) // Obligatorio.
    private Long productoId; // Id del producto comprado (no es relacion, para conservarlo aunque se borre el producto).

    @Column(nullable = false) // Obligatorio.
    private String nombre; // Nombre del producto al momento de la compra.

    private String imagenUrl; // Imagen del producto al momento de la compra.

    // Precio de lista y precio cobrado (con el descuento aplicado).
    @Column(nullable = false) // Obligatorio.
    private Long precioOriginal; // Precio sin descuento.

    @Column(nullable = false) // Obligatorio.
    private Long precioUnitario; // Precio cobrado por unidad (con descuento).

    @Column(nullable = false) // Obligatorio.
    private Integer cantidad; // Unidades compradas.

    @Column(nullable = false) // Obligatorio.
    private Long subtotal; // precioUnitario * cantidad.

    public Long getId() { return id; } // Devuelve el id.
    public void setId(Long id) { this.id = id; } // Cambia el id.
    public Pedido getPedido() { return pedido; } // Devuelve el pedido padre.
    public void setPedido(Pedido pedido) { this.pedido = pedido; } // Asigna el pedido padre.
    public Long getProductoId() { return productoId; } // Devuelve el id del producto.
    public void setProductoId(Long productoId) { this.productoId = productoId; } // Cambia el id del producto.
    public String getNombre() { return nombre; } // Devuelve el nombre.
    public void setNombre(String nombre) { this.nombre = nombre; } // Cambia el nombre.
    public String getImagenUrl() { return imagenUrl; } // Devuelve la imagen.
    public void setImagenUrl(String imagenUrl) { this.imagenUrl = imagenUrl; } // Cambia la imagen.
    public Long getPrecioOriginal() { return precioOriginal; } // Devuelve el precio original.
    public void setPrecioOriginal(Long precioOriginal) { this.precioOriginal = precioOriginal; } // Cambia el precio original.
    public Long getPrecioUnitario() { return precioUnitario; } // Devuelve el precio cobrado.
    public void setPrecioUnitario(Long precioUnitario) { this.precioUnitario = precioUnitario; } // Cambia el precio cobrado.
    public Integer getCantidad() { return cantidad; } // Devuelve la cantidad.
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; } // Cambia la cantidad.
    public Long getSubtotal() { return subtotal; } // Devuelve el subtotal.
    public void setSubtotal(Long subtotal) { this.subtotal = subtotal; } // Cambia el subtotal.
} // Fin de la entidad.
