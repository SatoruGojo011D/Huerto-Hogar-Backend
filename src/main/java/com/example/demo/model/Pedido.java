package com.example.demo.model; // Paquete de las entidades.

import jakarta.persistence.*; // Anotaciones JPA.

import java.time.LocalDateTime; // Fecha y hora.
import java.util.ArrayList; // Implementacion de lista.
import java.util.List; // Interfaz de lista.

// Pedido (boleta) de la tienda. Los montos los calcula el servidor (ver PedidoService).
@Entity // Tabla "pedido" en MySQL.
public class Pedido { // Inicio de la entidad.

    @Id // Clave primaria.
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Id autoincremental.
    private Long id; // Identificador interno del pedido.

    // Codigo que ve el cliente, por ejemplo "HH-48213".
    @Column(unique = true, nullable = false, length = 12) // Unico y obligatorio.
    private String codigo; // Sirve para el seguimiento publico.

    @Column(nullable = false) // Obligatorio.
    private LocalDateTime fecha; // Momento en que se hizo la compra.

    // Fecha de entrega elegida por el cliente (texto, por ejemplo "2026-12-01").
    @Column(length = 40) // Hasta 40 caracteres.
    private String fechaEntrega; // Opcional.

    // 1 Confirmado, 2 En preparacion, 3 En camino, 4 Entregado.
    @Column(nullable = false) // Obligatorio.
    private Integer estado = 1; // Todo pedido nuevo parte como "Confirmado".

    // Cliente con cuenta. Es null en las compras sin cuenta o si la cuenta se elimino.
    @ManyToOne(fetch = FetchType.LAZY) // Muchos pedidos pueden ser de un usuario; se carga solo si se usa.
    @JoinColumn(name = "usuario_id") // Columna de clave foranea hacia la tabla usuario.
    private Usuario usuario; // Dueño del pedido (puede ser null).

    @Column(nullable = false, length = 120) // Obligatorio.
    private String clienteNombre; // Nombre y apellidos escritos en el checkout.

    @Column(nullable = false, length = 120) // Obligatorio.
    private String clienteCorreo; // Correo escrito en el checkout.

    @Column(nullable = false, length = 150) // Obligatorio.
    private String calle; // Calle y numero de despacho.

    @Column(length = 30) // Opcional.
    private String departamento; // Departamento o casa.

    @Column(nullable = false, length = 80) // Obligatorio.
    private String region; // Region de despacho.

    @Column(nullable = false, length = 80) // Obligatorio.
    private String comuna; // Comuna de despacho.

    @Column(length = 300) // Opcional.
    private String indicaciones; // Indicaciones para el repartidor.

    // Montos en pesos chilenos (enteros).
    @Column(nullable = false) // Obligatorio.
    private Long subtotal; // Suma de las lineas (neto).

    @Column(nullable = false) // Obligatorio.
    private Long iva; // 19 % del neto.

    @Column(nullable = false) // Obligatorio.
    private Long despacho; // Costo de envio ($0 si el neto es de $25.000 o mas).

    @Column(nullable = false) // Obligatorio.
    private Long total; // subtotal + iva + despacho.

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true) // Un pedido tiene muchas lineas; se guardan y borran junto con el pedido.
    private List<DetallePedido> detalles = new ArrayList<>(); // Productos comprados.

    public void agregarDetalle(DetallePedido detalle) { // Agrega una linea manteniendo la relacion en ambos lados.
        detalle.setPedido(this); // La linea apunta a este pedido.
        detalles.add(detalle); // El pedido incluye la linea.
    } // Fin de agregarDetalle.

    public Long getId() { return id; } // Devuelve el id.
    public void setId(Long id) { this.id = id; } // Cambia el id.
    public String getCodigo() { return codigo; } // Devuelve el codigo.
    public void setCodigo(String codigo) { this.codigo = codigo; } // Cambia el codigo.
    public LocalDateTime getFecha() { return fecha; } // Devuelve la fecha de compra.
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; } // Cambia la fecha de compra.
    public String getFechaEntrega() { return fechaEntrega; } // Devuelve la fecha de entrega.
    public void setFechaEntrega(String fechaEntrega) { this.fechaEntrega = fechaEntrega; } // Cambia la fecha de entrega.
    public Integer getEstado() { return estado; } // Devuelve el estado (1 a 4).
    public void setEstado(Integer estado) { this.estado = estado; } // Cambia el estado.
    public Usuario getUsuario() { return usuario; } // Devuelve el usuario dueño.
    public void setUsuario(Usuario usuario) { this.usuario = usuario; } // Cambia el usuario dueño.
    public String getClienteNombre() { return clienteNombre; } // Devuelve el nombre del cliente.
    public void setClienteNombre(String clienteNombre) { this.clienteNombre = clienteNombre; } // Cambia el nombre del cliente.
    public String getClienteCorreo() { return clienteCorreo; } // Devuelve el correo del cliente.
    public void setClienteCorreo(String clienteCorreo) { this.clienteCorreo = clienteCorreo; } // Cambia el correo del cliente.
    public String getCalle() { return calle; } // Devuelve la calle.
    public void setCalle(String calle) { this.calle = calle; } // Cambia la calle.
    public String getDepartamento() { return departamento; } // Devuelve el departamento.
    public void setDepartamento(String departamento) { this.departamento = departamento; } // Cambia el departamento.
    public String getRegion() { return region; } // Devuelve la region.
    public void setRegion(String region) { this.region = region; } // Cambia la region.
    public String getComuna() { return comuna; } // Devuelve la comuna.
    public void setComuna(String comuna) { this.comuna = comuna; } // Cambia la comuna.
    public String getIndicaciones() { return indicaciones; } // Devuelve las indicaciones.
    public void setIndicaciones(String indicaciones) { this.indicaciones = indicaciones; } // Cambia las indicaciones.
    public Long getSubtotal() { return subtotal; } // Devuelve el subtotal.
    public void setSubtotal(Long subtotal) { this.subtotal = subtotal; } // Cambia el subtotal.
    public Long getIva() { return iva; } // Devuelve el IVA.
    public void setIva(Long iva) { this.iva = iva; } // Cambia el IVA.
    public Long getDespacho() { return despacho; } // Devuelve el costo de despacho.
    public void setDespacho(Long despacho) { this.despacho = despacho; } // Cambia el costo de despacho.
    public Long getTotal() { return total; } // Devuelve el total.
    public void setTotal(Long total) { this.total = total; } // Cambia el total.
    public List<DetallePedido> getDetalles() { return detalles; } // Devuelve las lineas del pedido.
} // Fin de la entidad.
