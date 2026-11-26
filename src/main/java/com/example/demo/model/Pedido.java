package com.example.demo.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Pedido (boleta) de la tienda. Los montos los calcula el servidor (ver PedidoService).
@Entity
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Codigo que ve el cliente, por ejemplo "HH-48213".
    @Column(unique = true, nullable = false, length = 12)
    private String codigo;

    @Column(nullable = false)
    private LocalDateTime fecha;

    // Fecha de entrega elegida por el cliente (texto, por ejemplo "2026-12-01").
    @Column(length = 40)
    private String fechaEntrega;

    // 1 Confirmado, 2 En preparacion, 3 En camino, 4 Entregado.
    @Column(nullable = false)
    private Integer estado = 1;

    // Cliente con cuenta. Es null en las compras sin cuenta o si la cuenta se elimino.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(nullable = false, length = 120)
    private String clienteNombre;

    @Column(nullable = false, length = 120)
    private String clienteCorreo;

    @Column(nullable = false, length = 150)
    private String calle;

    @Column(length = 30)
    private String departamento;

    @Column(nullable = false, length = 80)
    private String region;

    @Column(nullable = false, length = 80)
    private String comuna;

    @Column(length = 300)
    private String indicaciones;

    // Montos en pesos chilenos (enteros).
    @Column(nullable = false)
    private Long subtotal;

    @Column(nullable = false)
    private Long iva;

    @Column(nullable = false)
    private Long despacho;

    @Column(nullable = false)
    private Long total;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetallePedido> detalles = new ArrayList<>();

    public void agregarDetalle(DetallePedido detalle) {
        detalle.setPedido(this);
        detalles.add(detalle);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public String getFechaEntrega() { return fechaEntrega; }
    public void setFechaEntrega(String fechaEntrega) { this.fechaEntrega = fechaEntrega; }
    public Integer getEstado() { return estado; }
    public void setEstado(Integer estado) { this.estado = estado; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public String getClienteNombre() { return clienteNombre; }
    public void setClienteNombre(String clienteNombre) { this.clienteNombre = clienteNombre; }
    public String getClienteCorreo() { return clienteCorreo; }
    public void setClienteCorreo(String clienteCorreo) { this.clienteCorreo = clienteCorreo; }
    public String getCalle() { return calle; }
    public void setCalle(String calle) { this.calle = calle; }
    public String getDepartamento() { return departamento; }
    public void setDepartamento(String departamento) { this.departamento = departamento; }
    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }
    public String getComuna() { return comuna; }
    public void setComuna(String comuna) { this.comuna = comuna; }
    public String getIndicaciones() { return indicaciones; }
    public void setIndicaciones(String indicaciones) { this.indicaciones = indicaciones; }
    public Long getSubtotal() { return subtotal; }
    public void setSubtotal(Long subtotal) { this.subtotal = subtotal; }
    public Long getIva() { return iva; }
    public void setIva(Long iva) { this.iva = iva; }
    public Long getDespacho() { return despacho; }
    public void setDespacho(Long despacho) { this.despacho = despacho; }
    public Long getTotal() { return total; }
    public void setTotal(Long total) { this.total = total; }
    public List<DetallePedido> getDetalles() { return detalles; }
}
