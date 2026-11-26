package com.example.demo.service;

import com.example.demo.dto.DetallePedidoResponse;
import com.example.demo.dto.ItemPedidoRequest;
import com.example.demo.dto.PedidoRequest;
import com.example.demo.dto.PedidoResponse;
import com.example.demo.dto.ReporteResponse;
import com.example.demo.dto.SeguimientoResponse;
import com.example.demo.exception.ApiException;
import com.example.demo.model.DetallePedido;
import com.example.demo.model.Pedido;
import com.example.demo.model.Producto;
import com.example.demo.model.Usuario;
import com.example.demo.repository.PedidoRepository;
import com.example.demo.repository.ProductoRepository;
import com.example.demo.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Reglas de negocio de los pedidos. Todo se calcula en el servidor, no se confia en los montos del navegador:
//  - el precio de cada producto sale de la base de datos, con su descuento aplicado;
//  - IVA del 19 % sobre el neto;
//  - despacho de $2.990, gratis desde $25.000 de neto;
//  - se valida y se descuenta el stock en la misma transaccion (si falta stock, no se guarda nada).
@Service
public class PedidoService {

    public static final double IVA = 0.19;
    public static final long ENVIO_GRATIS_DESDE = 25_000;
    public static final long COSTO_DESPACHO = 2_990;
    public static final List<String> ESTADOS = List.of("Confirmado", "En preparación", "En camino", "Entregado");

    private final PedidoRepository pedidoRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final SecureRandom random = new SecureRandom();

    public PedidoService(PedidoRepository pedidoRepository, ProductoRepository productoRepository, UsuarioRepository usuarioRepository) {
        this.pedidoRepository = pedidoRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // Precio con descuento, redondeado al peso (igual que el frontend).
    public static long precioConDescuento(double precio, Integer descuento) {
        int d = descuento == null ? 0 : Math.max(0, Math.min(90, descuento));
        return Math.round(precio * (100 - d) / 100.0);
    }

    public static long calcularIva(long neto) {
        return Math.round(neto * IVA);
    }

    public static long calcularDespacho(long neto) {
        return neto == 0 || neto >= ENVIO_GRATIS_DESDE ? 0 : COSTO_DESPACHO;
    }

    // Crea el pedido. "username" es null en una compra sin cuenta.
    @Transactional
    public PedidoResponse crear(PedidoRequest datos, String username) {
        // Une las lineas repetidas del mismo producto.
        Map<Long, Integer> cantidades = new LinkedHashMap<>();
        for (ItemPedidoRequest item : datos.items()) cantidades.merge(item.productoId(), item.cantidad(), Integer::sum);

        Pedido pedido = new Pedido();
        long neto = 0;
        for (Map.Entry<Long, Integer> linea : cantidades.entrySet()) {
            Producto producto = productoRepository.findByIdParaActualizar(linea.getKey())
                    .orElseThrow(() -> ApiException.noEncontrado("Uno de los productos del carrito ya no existe."));
            int cantidad = linea.getValue();
            int stock = producto.getStock() == null ? 0 : producto.getStock();
            if (cantidad > stock) {
                throw ApiException.conflicto("Stock insuficiente para " + producto.getNombre() + ": quedan " + stock + ".");
            }
            producto.setStock(stock - cantidad);

            long precioUnitario = precioConDescuento(producto.getPrecio(), producto.getDescuento());
            DetallePedido detalle = new DetallePedido();
            detalle.setProductoId(producto.getId());
            detalle.setNombre(producto.getNombre());
            detalle.setImagenUrl(producto.getImagenUrl());
            detalle.setPrecioOriginal(Math.round(producto.getPrecio()));
            detalle.setPrecioUnitario(precioUnitario);
            detalle.setCantidad(cantidad);
            detalle.setSubtotal(precioUnitario * cantidad);
            pedido.agregarDetalle(detalle);
            neto += detalle.getSubtotal();
        }

        pedido.setCodigo(nuevoCodigo());
        pedido.setFecha(LocalDateTime.now());
        pedido.setFechaEntrega(vacioANull(datos.fechaEntrega()));
        pedido.setEstado(1);
        pedido.setUsuario(username == null ? null : usuarioRepository.findByUsername(username).orElse(null));
        pedido.setClienteNombre((datos.nombre().trim() + " " + datos.apellidos().trim()).trim());
        pedido.setClienteCorreo(datos.correo().trim().toLowerCase());
        pedido.setCalle(datos.calle().trim());
        pedido.setDepartamento(vacioANull(datos.departamento()));
        pedido.setRegion(datos.region().trim());
        pedido.setComuna(datos.comuna().trim());
        pedido.setIndicaciones(vacioANull(datos.indicaciones()));
        pedido.setSubtotal(neto);
        pedido.setIva(calcularIva(neto));
        pedido.setDespacho(calcularDespacho(neto));
        pedido.setTotal(neto + pedido.getIva() + pedido.getDespacho());
        return aRespuesta(pedidoRepository.save(pedido));
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listar() {
        return pedidoRepository.findAllByOrderByFechaDesc().stream().map(this::aRespuesta).toList();
    }

    @Transactional(readOnly = true)
    public PedidoResponse obtener(Long id) {
        return aRespuesta(buscar(id));
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> deUsuario(Long usuarioId) {
        if (!usuarioRepository.existsById(usuarioId)) throw ApiException.noEncontrado("Usuario no encontrado.");
        return pedidoRepository.findByUsuarioIdOrderByFechaDesc(usuarioId).stream().map(this::aRespuesta).toList();
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> misPedidos(String username) {
        Optional<Usuario> usuario = usuarioRepository.findByUsername(username);
        return usuario.map(u -> deUsuario(u.getId())).orElse(List.of());
    }

    @Transactional(readOnly = true)
    public SeguimientoResponse seguimiento(String codigo) {
        Pedido p = pedidoRepository.findByCodigo(codigo.trim().toUpperCase())
                .orElseThrow(() -> ApiException.noEncontrado("No encontramos un pedido con ese código."));
        return new SeguimientoResponse(p.getCodigo(), p.getEstado(), nombreEstado(p.getEstado()), p.getFecha(), p.getFechaEntrega());
    }

    @Transactional
    public PedidoResponse cambiarEstado(Long id, int estado) {
        Pedido p = buscar(id);
        p.setEstado(estado);
        return aRespuesta(p);
    }

    // Resumen para el dashboard y los reportes del panel.
    @Transactional(readOnly = true)
    public ReporteResponse reporte() {
        List<Pedido> pedidos = pedidoRepository.findAll();
        long ventas = pedidos.stream().mapToLong(Pedido::getTotal).sum();

        Map<String, Long> porEstado = new LinkedHashMap<>();
        ESTADOS.forEach(e -> porEstado.put(e, 0L));
        pedidos.forEach(p -> porEstado.merge(nombreEstado(p.getEstado()), 1L, Long::sum));

        Map<String, long[]> porProducto = new LinkedHashMap<>();
        pedidos.forEach(p -> p.getDetalles().forEach(d -> {
            long[] acumulado = porProducto.computeIfAbsent(d.getNombre(), k -> new long[2]);
            acumulado[0] += d.getCantidad();
            acumulado[1] += d.getSubtotal();
        }));
        List<ReporteResponse.ProductoVendido> masVendidos = porProducto.entrySet().stream()
                .map(e -> new ReporteResponse.ProductoVendido(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .sorted(Comparator.comparingLong(ReporteResponse.ProductoVendido::unidades).reversed())
                .toList();
        long unidades = masVendidos.stream().mapToLong(ReporteResponse.ProductoVendido::unidades).sum();

        return new ReporteResponse(ventas, pedidos.size(), pedidos.isEmpty() ? 0 : Math.round((double) ventas / pedidos.size()),
                unidades, usuarioRepository.count(), productoRepository.count(),
                productoRepository.findByStockLessThanEqualOrderByStockAsc(CatalogoService.STOCK_CRITICO).size(),
                porEstado, masVendidos);
    }

    private Pedido buscar(Long id) {
        return pedidoRepository.findById(id).orElseThrow(() -> ApiException.noEncontrado("Pedido no encontrado."));
    }

    private String nuevoCodigo() {
        String codigo;
        do {
            codigo = "HH-" + (10000 + random.nextInt(90000));
        } while (pedidoRepository.existsByCodigo(codigo));
        return codigo;
    }

    private static String nombreEstado(Integer estado) {
        int i = estado == null ? 1 : estado;
        return i >= 1 && i <= ESTADOS.size() ? ESTADOS.get(i - 1) : ESTADOS.get(0);
    }

    private static String vacioANull(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private PedidoResponse aRespuesta(Pedido p) {
        List<DetallePedidoResponse> items = p.getDetalles().stream()
                .map(d -> new DetallePedidoResponse(d.getProductoId(), d.getNombre(), d.getImagenUrl(), d.getPrecioOriginal(),
                        d.getPrecioUnitario(), d.getCantidad(), d.getSubtotal()))
                .toList();
        return new PedidoResponse(p.getId(), p.getCodigo(), p.getFecha(), p.getFechaEntrega(), p.getEstado(),
                nombreEstado(p.getEstado()), p.getUsuario() == null ? null : p.getUsuario().getId(),
                p.getClienteNombre(), p.getClienteCorreo(), p.getCalle(), p.getDepartamento(), p.getRegion(), p.getComuna(),
                p.getIndicaciones(), p.getSubtotal(), p.getIva(), p.getDespacho(), p.getTotal(), items);
    }
}
