package com.example.demo.service; // Paquete de los servicios (reglas de negocio).

import com.example.demo.dto.CategoriaRequest; // Datos de entrada de una categoria.
import com.example.demo.dto.CategoriaResponse; // Datos de salida de una categoria.
import com.example.demo.dto.ProductoRequest; // Datos de entrada de un producto.
import com.example.demo.exception.ApiException; // Errores con codigo HTTP.
import com.example.demo.model.Categoria; // Entidad categoria.
import com.example.demo.model.Producto; // Entidad producto.
import com.example.demo.repository.CategoriaRepository; // Acceso a la tabla categoria.
import com.example.demo.repository.ProductoRepository; // Acceso a la tabla producto.
import org.springframework.stereotype.Service; // Marca la clase como servicio.
import org.springframework.transaction.annotation.Transactional; // Ejecuta el metodo dentro de una transaccion.

import java.util.List; // Lista.

// Reglas de negocio del catalogo: productos y categorias.
@Service // Spring crea una instancia y la inyecta en los controladores.
public class CatalogoService { // Inicio del servicio.

    // Un producto con este stock o menos aparece en "Stock critico" del panel.
    public static final int STOCK_CRITICO = 10; // Umbral de stock critico.

    private final ProductoRepository productoRepository; // Repositorio de productos.
    private final CategoriaRepository categoriaRepository; // Repositorio de categorias.

    public CatalogoService(ProductoRepository productoRepository, CategoriaRepository categoriaRepository) { // Spring inyecta los repositorios.
        this.productoRepository = productoRepository; // Guarda el de productos.
        this.categoriaRepository = categoriaRepository; // Guarda el de categorias.
    } // Fin del constructor.

    // ---- Productos ----

    @Transactional(readOnly = true) // Transaccion de solo lectura.
    public List<Producto> listarProductos(String categoria) { // Lista productos, con filtro opcional.
        return categoria == null || categoria.isBlank() // Si no se pidio categoria...
                ? productoRepository.findAll() // ...devuelve todos...
                : productoRepository.findByCategoriaIgnoreCase(categoria.trim()); // ...si no, solo los de esa categoria.
    } // Fin de listarProductos.

    @Transactional(readOnly = true) // Solo lectura.
    public List<Producto> productosConStockCritico() { // Productos con poco stock.
        return productoRepository.findByStockLessThanEqualOrderByStockAsc(STOCK_CRITICO); // Stock <= 10, del menor al mayor.
    } // Fin de productosConStockCritico.

    @Transactional(readOnly = true) // Solo lectura.
    public Producto obtenerProducto(Long id) { // Busca un producto por id.
        return productoRepository.findById(id).orElseThrow(() -> ApiException.noEncontrado("Producto no encontrado.")); // Lo devuelve o responde 404.
    } // Fin de obtenerProducto.

    @Transactional // Transaccion de escritura.
    public Producto crearProducto(ProductoRequest datos) { // Crea un producto.
        Producto p = new Producto(); // Producto nuevo vacio.
        aplicar(p, datos); // Copia los datos recibidos.
        return productoRepository.save(p); // INSERT y devuelve el producto con su id.
    } // Fin de crearProducto.

    @Transactional // Transaccion de escritura.
    public Producto actualizarProducto(Long id, ProductoRequest datos) { // Edita un producto.
        Producto p = obtenerProducto(id); // Lo busca (404 si no existe).
        aplicar(p, datos); // Copia los datos nuevos.
        return p; // Al terminar la transaccion, JPA hace el UPDATE automaticamente.
    } // Fin de actualizarProducto.

    @Transactional // Transaccion de escritura.
    public void eliminarProducto(Long id) { // Elimina un producto.
        productoRepository.delete(obtenerProducto(id)); // Lo busca (404 si no existe) y hace el DELETE.
    } // Fin de eliminarProducto.

    // Copia los datos validados al producto. Si la categoria no existe, se crea (asi siempre aparece en el panel).
    private void aplicar(Producto p, ProductoRequest d) { // p = producto destino, d = datos recibidos.
        String categoria = asegurarCategoria(d.categoria().trim()); // Nombre de categoria existente o recien creada.
        p.setNombre(d.nombre().trim()); // Nombre sin espacios sobrantes.
        p.setDescripcion(d.descripcion()); // Descripcion.
        p.setCategoria(categoria); // Categoria.
        p.setPrecio(d.precio()); // Precio.
        p.setDescuento(d.descuento() == null ? 0 : d.descuento()); // Descuento (0 si no vino).
        p.setStock(d.stock()); // Stock.
        p.setUnidad(d.unidad()); // Unidad.
        p.setOrigen(d.origen()); // Origen.
        p.setPracticas(d.practicas()); // Practicas.
        p.setImpacto(d.impacto()); // Impacto.
        p.setImagenUrl(d.imagenUrl()); // Imagen.
    } // Fin de aplicar.

    // Devuelve el nombre tal como esta guardado (respeta mayusculas) o crea la categoria.
    @Transactional // Puede escribir.
    public String asegurarCategoria(String nombre) { // Garantiza que la categoria exista.
        return categoriaRepository.findByNombreIgnoreCase(nombre) // Busca sin importar mayusculas...
                .map(Categoria::getNombre) // ...si existe, usa su nombre guardado...
                .orElseGet(() -> { // ...si no existe:
                    Categoria c = new Categoria(); // crea una categoria nueva,
                    c.setNombre(nombre); // le pone el nombre,
                    return categoriaRepository.save(c).getNombre(); // la guarda y devuelve su nombre.
                }); // Fin de orElseGet.
    } // Fin de asegurarCategoria.

    // ---- Categorias ----

    @Transactional(readOnly = true) // Solo lectura.
    public List<CategoriaResponse> listarCategorias() { // Lista las categorias.
        return categoriaRepository.findAllByOrderByNombreAsc().stream().map(this::aRespuesta).toList(); // Ordenadas por nombre y convertidas a DTO.
    } // Fin de listarCategorias.

    @Transactional // Escritura.
    public CategoriaResponse crearCategoria(CategoriaRequest datos) { // Crea una categoria.
        String nombre = datos.nombre().trim(); // Nombre sin espacios sobrantes.
        if (categoriaRepository.existsByNombreIgnoreCase(nombre)) throw ApiException.conflicto("Ya existe una categoría con ese nombre."); // 409 si se repite.
        Categoria c = new Categoria(); // Nueva categoria.
        c.setNombre(nombre); // Nombre.
        c.setDescripcion(datos.descripcion()); // Descripcion.
        return aRespuesta(categoriaRepository.save(c)); // INSERT y devuelve el DTO.
    } // Fin de crearCategoria.

    // Renombrar una categoria tambien actualiza todos sus productos.
    @Transactional // Escritura (todo o nada).
    public CategoriaResponse actualizarCategoria(Long id, CategoriaRequest datos) { // Renombra una categoria.
        Categoria c = buscarCategoria(id); // La busca (404 si no existe).
        String nuevo = datos.nombre().trim(); // Nombre nuevo.
        categoriaRepository.findByNombreIgnoreCase(nuevo) // Busca otra categoria con ese nombre...
                .filter(otra -> !otra.getId().equals(id)) // ...que no sea la misma...
                .ifPresent(otra -> { throw ApiException.conflicto("Ya existe una categoría con ese nombre."); }); // ...si existe, 409.
        if (!c.getNombre().equals(nuevo)) productoRepository.renombrarCategoria(c.getNombre(), nuevo); // Si cambio el nombre, actualiza los productos.
        c.setNombre(nuevo); // Nombre nuevo.
        c.setDescripcion(datos.descripcion()); // Descripcion nueva.
        return aRespuesta(c); // JPA guarda los cambios al terminar.
    } // Fin de actualizarCategoria.

    @Transactional // Escritura.
    public void eliminarCategoria(Long id) { // Elimina una categoria.
        Categoria c = buscarCategoria(id); // La busca (404 si no existe).
        if (productoRepository.countByCategoriaIgnoreCase(c.getNombre()) > 0) { // Si tiene productos...
            throw ApiException.conflicto("No se puede eliminar: hay productos asociados a esta categoría."); // ...responde 409.
        } // Fin del if.
        categoriaRepository.delete(c); // DELETE.
    } // Fin de eliminarCategoria.

    private Categoria buscarCategoria(Long id) { // Busca una categoria por id.
        return categoriaRepository.findById(id).orElseThrow(() -> ApiException.noEncontrado("Categoría no encontrada.")); // O 404.
    } // Fin de buscarCategoria.

    private CategoriaResponse aRespuesta(Categoria c) { // Convierte la entidad en DTO.
        return new CategoriaResponse(c.getId(), c.getNombre(), c.getDescripcion(), // Datos de la categoria...
                productoRepository.countByCategoriaIgnoreCase(c.getNombre())); // ...y cuantos productos tiene.
    } // Fin de aRespuesta.
} // Fin del servicio.
