package com.example.demo.service; // Paquete de los servicios.

import com.example.demo.dto.DetallePedidoResponse; // Linea del pedido (salida).
import com.example.demo.dto.ItemPedidoRequest; // Item del carrito (entrada).
import com.example.demo.dto.PedidoRequest; // Checkout (entrada).
import com.example.demo.dto.PedidoResponse; // Pedido (salida).
import com.example.demo.dto.ReporteResponse; // Reporte de ventas.
import com.example.demo.dto.SeguimientoResponse; // Seguimiento publico.
import com.example.demo.exception.ApiException; // Errores con codigo HTTP.
import com.example.demo.model.DetallePedido; // Entidad linea de pedido.
import com.example.demo.model.Pedido; // Entidad pedido.
import com.example.demo.model.Producto; // Entidad producto.
import com.example.demo.model.Usuario; // Entidad usuario.
import com.example.demo.repository.PedidoRepository; // Tabla pedido.
import com.example.demo.repository.ProductoRepository; // Tabla producto.
import com.example.demo.repository.UsuarioRepository; // Tabla usuario.
import org.springframework.stereotype.Service; // Marca la clase como servicio.
import org.springframework.transaction.annotation.Transactional; // Transacciones.

import java.security.SecureRandom; // Generador de numeros aleatorios seguro.
import java.time.LocalDateTime; // Fecha y hora.
import java.util.Comparator; // Para ordenar.
import java.util.LinkedHashMap; // Mapa que conserva el orden.
import java.util.List; // Lista.
import java.util.Map; // Mapa.
import java.util.Optional; // Valor que puede no existir.

// Reglas de negocio de los pedidos. Todo se calcula en el servidor, no se confia en los montos del navegador:
//  - el precio de cada producto sale de la base de datos, con su descuento aplicado;
//  - IVA del 19 % sobre el neto;
//  - despacho de $2.990, gratis desde $25.000 de neto;
//  - se valida y se descuenta el stock en la misma transaccion (si falta stock, no se guarda nada).
@Service // Spring crea una instancia y la inyecta.
public class PedidoService { // Inicio del servicio.

    public static final double IVA = 0.19; // Tasa de IVA (19 %).
    public static final long ENVIO_GRATIS_DESDE = 25_000; // Neto minimo para envio gratis.
    public static final long COSTO_DESPACHO = 2_990; // Costo de envio normal.
    public static final List<String> ESTADOS = List.of("Confirmado", "En preparación", "En camino", "Entregado"); // Nombres de los estados 1 a 4.

    private final PedidoRepository pedidoRepository; // Repositorio de pedidos.
    private final ProductoRepository productoRepository; // Repositorio de productos.
    private final UsuarioRepository usuarioRepository; // Repositorio de usuarios.
    private final SecureRandom random = new SecureRandom(); // Para generar codigos HH-xxxxx.

    public PedidoService(PedidoRepository pedidoRepository, ProductoRepository productoRepository, UsuarioRepository usuarioRepository) { // Spring inyecta los repositorios.
        this.pedidoRepository = pedidoRepository; // Guarda el de pedidos.
        this.productoRepository = productoRepository; // Guarda el de productos.
        this.usuarioRepository = usuarioRepository; // Guarda el de usuarios.
    } // Fin del constructor.

    // Precio con descuento, redondeado al peso (igual que el frontend).
    public static long precioConDescuento(double precio, Integer descuento) { // Calcula el precio final.
        int d = descuento == null ? 0 : Math.max(0, Math.min(90, descuento)); // Limita el descuento entre 0 y 90.
        return Math.round(precio * (100 - d) / 100.0); // Aplica el porcentaje y redondea.
    } // Fin de precioConDescuento.

    public static long calcularIva(long neto) { // Calcula el IVA.
        return Math.round(neto * IVA); // 19 % del neto, redondeado.
    } // Fin de calcularIva.

    public static long calcularDespacho(long neto) { // Calcula el costo de envio.
        return neto == 0 || neto >= ENVIO_GRATIS_DESDE ? 0 : COSTO_DESPACHO; // Gratis si no hay productos o si supera $25.000.
    } // Fin de calcularDespacho.

    // Crea el pedido. "username" es null en una compra sin cuenta.
    @Transactional // Todo o nada: si algo falla, se deshacen los cambios de stock.
    public PedidoResponse crear(PedidoRequest datos, String username) { // Recibe el checkout y el usuario (opcional).
        // Une las lineas repetidas del mismo producto.
        Map<Long, Integer> cantidades = new LinkedHashMap<>(); // productoId -> cantidad total.
        for (ItemPedidoRequest item : datos.items()) cantidades.merge(item.productoId(), item.cantidad(), Integer::sum); // Suma cantidades del mismo producto.

        Pedido pedido = new Pedido(); // Pedido nuevo.
        long neto = 0; // Acumulador del subtotal.
        for (Map.Entry<Long, Integer> linea : cantidades.entrySet()) { // Recorre cada producto del carrito.
            Producto producto = productoRepository.findByIdParaActualizar(linea.getKey()) // Lee el producto bloqueando su fila...
                    .orElseThrow(() -> ApiException.noEncontrado("Uno de los productos del carrito ya no existe.")); // ...o 404.
            int cantidad = linea.getValue(); // Cantidad pedida.
            int stock = producto.getStock() == null ? 0 : producto.getStock(); // Stock actual (0 si es null).
            if (cantidad > stock) { // Si no alcanza el stock...
                throw ApiException.conflicto("Stock insuficiente para " + producto.getNombre() + ": quedan " + stock + "."); // ...409 y se cancela todo.
            } // Fin del if.
            producto.setStock(stock - cantidad); // Descuenta el stock (UPDATE al terminar la transaccion).

            long precioUnitario = precioConDescuento(producto.getPrecio(), producto.getDescuento()); // Precio real desde la base de datos.
            DetallePedido detalle = new DetallePedido(); // Nueva linea.
            detalle.setProductoId(producto.getId()); // Id del producto.
            detalle.setNombre(producto.getNombre()); // Copia del nombre.
            detalle.setImagenUrl(producto.getImagenUrl()); // Copia de la imagen.
            detalle.setPrecioOriginal(Math.round(producto.getPrecio())); // Precio sin descuento.
            detalle.setPrecioUnitario(precioUnitario); // Precio cobrado.
            detalle.setCantidad(cantidad); // Cantidad.
            detalle.setSubtotal(precioUnitario * cantidad); // Subtotal de la linea.
            pedido.agregarDetalle(detalle); // Agrega la linea al pedido.
            neto += detalle.getSubtotal(); // Suma al neto.
        } // Fin del for.

        pedido.setCodigo(nuevoCodigo()); // Codigo unico HH-xxxxx.
        pedido.setFecha(LocalDateTime.now()); // Fecha de compra: ahora.
        pedido.setFechaEntrega(vacioANull(datos.fechaEntrega())); // Fecha de entrega (o null).
        pedido.setEstado(1); // Estado inicial: Confirmado.
        pedido.setUsuario(username == null ? null : usuarioRepository.findByUsername(username).orElse(null)); // Asocia la cuenta si hay token.
        pedido.setClienteNombre((datos.nombre().trim() + " " + datos.apellidos().trim()).trim()); // "Nombre Apellidos".
        pedido.setClienteCorreo(datos.correo().trim().toLowerCase()); // Correo en minusculas.
        pedido.setCalle(datos.calle().trim()); // Calle.
        pedido.setDepartamento(vacioANull(datos.departamento())); // Departamento (o null).
        pedido.setRegion(datos.region().trim()); // Region.
        pedido.setComuna(datos.comuna().trim()); // Comuna.
        pedido.setIndicaciones(vacioANull(datos.indicaciones())); // Indicaciones (o null).
        pedido.setSubtotal(neto); // Neto.
        pedido.setIva(calcularIva(neto)); // IVA.
        pedido.setDespacho(calcularDespacho(neto)); // Despacho.
        pedido.setTotal(neto + pedido.getIva() + pedido.getDespacho()); // Total = neto + IVA + despacho.
        return aRespuesta(pedidoRepository.save(pedido)); // Guarda el pedido y sus lineas, y devuelve el DTO.
    } // Fin de crear.

    @Transactional(readOnly = true) // Solo lectura.
    public List<PedidoResponse> listar() { // Todos los pedidos (ADMIN).
        return pedidoRepository.findAllByOrderByFechaDesc().stream().map(this::aRespuesta).toList(); // Del mas nuevo al mas antiguo.
    } // Fin de listar.

    @Transactional(readOnly = true) // Solo lectura.
    public PedidoResponse obtener(Long id) { // Un pedido por id.
        return aRespuesta(buscar(id)); // O 404.
    } // Fin de obtener.

    @Transactional(readOnly = true) // Solo lectura.
    public List<PedidoResponse> deUsuario(Long usuarioId) { // Pedidos de un usuario.
        if (!usuarioRepository.existsById(usuarioId)) throw ApiException.noEncontrado("Usuario no encontrado."); // 404 si el usuario no existe.
        return pedidoRepository.findByUsuarioIdOrderByFechaDesc(usuarioId).stream().map(this::aRespuesta).toList(); // Sus pedidos convertidos a DTO.
    } // Fin de deUsuario.

    @Transactional(readOnly = true) // Solo lectura.
    public List<PedidoResponse> misPedidos(String username) { // Pedidos del usuario del token.
        Optional<Usuario> usuario = usuarioRepository.findByUsername(username); // Busca al usuario.
        return usuario.map(u -> deUsuario(u.getId())).orElse(List.of()); // Sus pedidos, o lista vacia.
    } // Fin de misPedidos.

    // Detalle de la boleta por su codigo. El cliente solo ve sus propias boletas; el admin ve cualquiera.
    // Si la boleta es de otra persona responde 404 (igual que si no existiera), asi no se puede adivinar que codigos existen.
    @Transactional(readOnly = true) // Solo lectura.
    public PedidoResponse boleta(String codigo, String username, boolean esAdmin) { // Codigo, usuario del token y si es admin.
        Pedido p = pedidoRepository.findByCodigo(codigo.trim().toUpperCase()) // Busca por codigo en mayusculas...
                .orElseThrow(() -> ApiException.noEncontrado("No encontramos una boleta con ese código.")); // ...o 404.
        boolean esDueno = p.getUsuario() != null && p.getUsuario().getUsername().equals(username); // ¿La compro este usuario?
        if (!esAdmin && !esDueno) throw ApiException.noEncontrado("No encontramos una boleta con ese código."); // Ajena: 404.
        return aRespuesta(p); // Boleta completa: cliente, direccion, productos y montos.
    } // Fin de boleta.

    @Transactional(readOnly = true) // Solo lectura.
    public SeguimientoResponse seguimiento(String codigo) { // Seguimiento publico.
        Pedido p = pedidoRepository.findByCodigo(codigo.trim().toUpperCase()) // Busca por codigo en mayusculas...
                .orElseThrow(() -> ApiException.noEncontrado("No encontramos un pedido con ese código.")); // ...o 404.
        return new SeguimientoResponse(p.getCodigo(), p.getEstado(), nombreEstado(p.getEstado()), p.getFecha(), p.getFechaEntrega()); // Solo datos no personales.
    } // Fin de seguimiento.

    @Transactional // Escritura.
    public PedidoResponse cambiarEstado(Long id, int estado) { // Cambia el estado (ADMIN).
        Pedido p = buscar(id); // Busca el pedido (404 si no existe).
        p.setEstado(estado); // Nuevo estado (UPDATE al terminar).
        return aRespuesta(p); // Devuelve el pedido actualizado.
    } // Fin de cambiarEstado.

    // Resumen para el dashboard y los reportes del panel.
    @Transactional(readOnly = true) // Solo lectura.
    public ReporteResponse reporte() { // Calcula las estadisticas.
        List<Pedido> pedidos = pedidoRepository.findAll(); // Todos los pedidos.
        long ventas = pedidos.stream().mapToLong(Pedido::getTotal).sum(); // Suma de los totales.

        Map<String, Long> porEstado = new LinkedHashMap<>(); // Estado -> cantidad.
        ESTADOS.forEach(e -> porEstado.put(e, 0L)); // Empieza todos los estados en 0.
        pedidos.forEach(p -> porEstado.merge(nombreEstado(p.getEstado()), 1L, Long::sum)); // Cuenta los pedidos de cada estado.

        Map<String, long[]> porProducto = new LinkedHashMap<>(); // Nombre -> [unidades, ventas].
        pedidos.forEach(p -> p.getDetalles().forEach(d -> { // Recorre cada linea de cada pedido.
            long[] acumulado = porProducto.computeIfAbsent(d.getNombre(), k -> new long[2]); // Obtiene (o crea) el acumulador.
            acumulado[0] += d.getCantidad(); // Suma unidades.
            acumulado[1] += d.getSubtotal(); // Suma dinero.
        })); // Fin del recorrido.
        List<ReporteResponse.ProductoVendido> masVendidos = porProducto.entrySet().stream() // Convierte el mapa en lista...
                .map(e -> new ReporteResponse.ProductoVendido(e.getKey(), e.getValue()[0], e.getValue()[1])) // ...de ProductoVendido...
                .sorted(Comparator.comparingLong(ReporteResponse.ProductoVendido::unidades).reversed()) // ...ordenada por unidades (mayor primero).
                .toList(); // Lista final.
        long unidades = masVendidos.stream().mapToLong(ReporteResponse.ProductoVendido::unidades).sum(); // Total de unidades vendidas.

        return new ReporteResponse(ventas, pedidos.size(), pedidos.isEmpty() ? 0 : Math.round((double) ventas / pedidos.size()), // Ventas, pedidos y ticket promedio...
                unidades, usuarioRepository.count(), productoRepository.count(), // ...unidades, usuarios y productos...
                productoRepository.findByStockLessThanEqualOrderByStockAsc(CatalogoService.STOCK_CRITICO).size(), // ...productos con stock critico...
                porEstado, masVendidos); // ...pedidos por estado y ranking.
    } // Fin de reporte.

    private Pedido buscar(Long id) { // Busca un pedido por id.
        return pedidoRepository.findById(id).orElseThrow(() -> ApiException.noEncontrado("Pedido no encontrado.")); // O 404.
    } // Fin de buscar.

    private String nuevoCodigo() { // Genera un codigo que no este usado.
        String codigo; // Codigo candidato.
        do { // Repite...
            codigo = "HH-" + (10000 + random.nextInt(90000)); // ...un numero aleatorio de 5 cifras (10000 a 99999)...
        } while (pedidoRepository.existsByCodigo(codigo)); // ...mientras ya exista.
        return codigo; // Codigo unico.
    } // Fin de nuevoCodigo.

    private static String nombreEstado(Integer estado) { // Convierte 1..4 en texto.
        int i = estado == null ? 1 : estado; // null se trata como 1.
        return i >= 1 && i <= ESTADOS.size() ? ESTADOS.get(i - 1) : ESTADOS.get(0); // Texto del estado (o "Confirmado" si es invalido).
    } // Fin de nombreEstado.

    private static String vacioANull(String valor) { // Normaliza textos opcionales.
        return valor == null || valor.isBlank() ? null : valor.trim(); // Vacio -> null; si no, sin espacios.
    } // Fin de vacioANull.

    private PedidoResponse aRespuesta(Pedido p) { // Convierte la entidad en DTO.
        List<DetallePedidoResponse> items = p.getDetalles().stream() // Recorre las lineas...
                .map(d -> new DetallePedidoResponse(d.getProductoId(), d.getNombre(), d.getImagenUrl(), d.getPrecioOriginal(), // ...convierte cada una...
                        d.getPrecioUnitario(), d.getCantidad(), d.getSubtotal())) // ...con sus montos...
                .toList(); // ...en una lista.
        return new PedidoResponse(p.getId(), p.getCodigo(), p.getFecha(), p.getFechaEntrega(), p.getEstado(), // Datos generales...
                nombreEstado(p.getEstado()), p.getUsuario() == null ? null : p.getUsuario().getId(), // ...estado en texto e id del usuario...
                p.getClienteNombre(), p.getClienteCorreo(), p.getCalle(), p.getDepartamento(), p.getRegion(), p.getComuna(), // ...cliente y direccion...
                p.getIndicaciones(), p.getSubtotal(), p.getIva(), p.getDespacho(), p.getTotal(), items); // ...montos y lineas.
    } // Fin de aRespuesta.
} // Fin del servicio.
