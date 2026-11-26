package com.example.demo.service;

import com.example.demo.dto.CategoriaRequest;
import com.example.demo.dto.CategoriaResponse;
import com.example.demo.dto.ProductoRequest;
import com.example.demo.exception.ApiException;
import com.example.demo.model.Categoria;
import com.example.demo.model.Producto;
import com.example.demo.repository.CategoriaRepository;
import com.example.demo.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Reglas de negocio del catalogo: productos y categorias.
@Service
public class CatalogoService {

    // Un producto con este stock o menos aparece en "Stock critico" del panel.
    public static final int STOCK_CRITICO = 10;

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;

    public CatalogoService(ProductoRepository productoRepository, CategoriaRepository categoriaRepository) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    // ---- Productos ----

    @Transactional(readOnly = true)
    public List<Producto> listarProductos(String categoria) {
        return categoria == null || categoria.isBlank()
                ? productoRepository.findAll()
                : productoRepository.findByCategoriaIgnoreCase(categoria.trim());
    }

    @Transactional(readOnly = true)
    public List<Producto> productosConStockCritico() {
        return productoRepository.findByStockLessThanEqualOrderByStockAsc(STOCK_CRITICO);
    }

    @Transactional(readOnly = true)
    public Producto obtenerProducto(Long id) {
        return productoRepository.findById(id).orElseThrow(() -> ApiException.noEncontrado("Producto no encontrado."));
    }

    @Transactional
    public Producto crearProducto(ProductoRequest datos) {
        Producto p = new Producto();
        aplicar(p, datos);
        return productoRepository.save(p);
    }

    @Transactional
    public Producto actualizarProducto(Long id, ProductoRequest datos) {
        Producto p = obtenerProducto(id);
        aplicar(p, datos);
        return p;
    }

    @Transactional
    public void eliminarProducto(Long id) {
        productoRepository.delete(obtenerProducto(id));
    }

    // Copia los datos validados al producto. Si la categoria no existe, se crea (asi siempre aparece en el panel).
    private void aplicar(Producto p, ProductoRequest d) {
        String categoria = asegurarCategoria(d.categoria().trim());
        p.setNombre(d.nombre().trim());
        p.setDescripcion(d.descripcion());
        p.setCategoria(categoria);
        p.setPrecio(d.precio());
        p.setDescuento(d.descuento() == null ? 0 : d.descuento());
        p.setStock(d.stock());
        p.setUnidad(d.unidad());
        p.setOrigen(d.origen());
        p.setPracticas(d.practicas());
        p.setImpacto(d.impacto());
        p.setImagenUrl(d.imagenUrl());
    }

    // Devuelve el nombre tal como esta guardado (respeta mayusculas) o crea la categoria.
    @Transactional
    public String asegurarCategoria(String nombre) {
        return categoriaRepository.findByNombreIgnoreCase(nombre)
                .map(Categoria::getNombre)
                .orElseGet(() -> {
                    Categoria c = new Categoria();
                    c.setNombre(nombre);
                    return categoriaRepository.save(c).getNombre();
                });
    }

    // ---- Categorias ----

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listarCategorias() {
        return categoriaRepository.findAllByOrderByNombreAsc().stream().map(this::aRespuesta).toList();
    }

    @Transactional
    public CategoriaResponse crearCategoria(CategoriaRequest datos) {
        String nombre = datos.nombre().trim();
        if (categoriaRepository.existsByNombreIgnoreCase(nombre)) throw ApiException.conflicto("Ya existe una categoría con ese nombre.");
        Categoria c = new Categoria();
        c.setNombre(nombre);
        c.setDescripcion(datos.descripcion());
        return aRespuesta(categoriaRepository.save(c));
    }

    // Renombrar una categoria tambien actualiza todos sus productos.
    @Transactional
    public CategoriaResponse actualizarCategoria(Long id, CategoriaRequest datos) {
        Categoria c = buscarCategoria(id);
        String nuevo = datos.nombre().trim();
        categoriaRepository.findByNombreIgnoreCase(nuevo)
                .filter(otra -> !otra.getId().equals(id))
                .ifPresent(otra -> { throw ApiException.conflicto("Ya existe una categoría con ese nombre."); });
        if (!c.getNombre().equals(nuevo)) productoRepository.renombrarCategoria(c.getNombre(), nuevo);
        c.setNombre(nuevo);
        c.setDescripcion(datos.descripcion());
        return aRespuesta(c);
    }

    @Transactional
    public void eliminarCategoria(Long id) {
        Categoria c = buscarCategoria(id);
        if (productoRepository.countByCategoriaIgnoreCase(c.getNombre()) > 0) {
            throw ApiException.conflicto("No se puede eliminar: hay productos asociados a esta categoría.");
        }
        categoriaRepository.delete(c);
    }

    private Categoria buscarCategoria(Long id) {
        return categoriaRepository.findById(id).orElseThrow(() -> ApiException.noEncontrado("Categoría no encontrada."));
    }

    private CategoriaResponse aRespuesta(Categoria c) {
        return new CategoriaResponse(c.getId(), c.getNombre(), c.getDescripcion(),
                productoRepository.countByCategoriaIgnoreCase(c.getNombre()));
    }
}
