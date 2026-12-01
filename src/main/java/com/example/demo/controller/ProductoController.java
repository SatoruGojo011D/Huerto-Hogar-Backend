package com.example.demo.controller; // Paquete de los controladores REST.

import com.example.demo.dto.ProductoRequest; // Datos de entrada de un producto.
import com.example.demo.model.Producto; // Entidad producto (se devuelve como JSON).
import com.example.demo.service.CatalogoService; // Logica del catalogo.
import io.swagger.v3.oas.annotations.Operation; // Documentacion del endpoint.
import io.swagger.v3.oas.annotations.security.SecurityRequirement; // Candado en Swagger.
import io.swagger.v3.oas.annotations.tags.Tag; // Grupo en Swagger.
import jakarta.validation.Valid; // Activa las validaciones.
import org.springframework.http.HttpStatus; // Codigos HTTP.
import org.springframework.web.bind.annotation.*; // Anotaciones web.

import java.util.List; // Lista.

@RestController // Clase que responde JSON.
@RequestMapping("/api/productos") // Rutas bajo /api/productos.
@Tag(name = "Productos", description = "Catálogo. Ver es público; crear, editar y eliminar requiere rol ADMIN") // Grupo en Swagger.
public class ProductoController { // Inicio del controlador.

    private final CatalogoService catalogo; // Servicio del catalogo.

    public ProductoController(CatalogoService catalogo) { // Spring inyecta el servicio.
        this.catalogo = catalogo; // Lo guarda.
    } // Fin del constructor.

    @GetMapping // GET /api/productos (publico).
    @Operation(summary = "Listar productos", description = "Opcionalmente filtra por categoría (?categoria=Frutas Frescas).") // Swagger.
    public List<Producto> listar(@RequestParam(required = false) String categoria) { // Parametro ?categoria= opcional.
        return catalogo.listarProductos(categoria); // Todos o solo los de esa categoria.
    } // Fin de listar.

    @GetMapping("/stock-critico") // GET /api/productos/stock-critico (publico).
    @Operation(summary = "Productos con stock crítico", description = "Productos con " + CatalogoService.STOCK_CRITICO + " unidades o menos.") // Swagger.
    public List<Producto> stockCritico() { // Sin parametros.
        return catalogo.productosConStockCritico(); // Productos con stock <= 10.
    } // Fin de stockCritico.

    @GetMapping("/{id}") // GET /api/productos/{id} (publico).
    @Operation(summary = "Obtener un producto") // Swagger.
    public Producto obtener(@PathVariable Long id) { // Toma el id de la URL.
        return catalogo.obtenerProducto(id); // Devuelve el producto o 404.
    } // Fin de obtener.

    @PostMapping // POST /api/productos (solo ADMIN).
    @ResponseStatus(HttpStatus.CREATED) // Responde 201.
    @SecurityRequirement(name = "bearerAuth") // Requiere token.
    @Operation(summary = "Crear producto (ADMIN)") // Swagger.
    public Producto crear(@Valid @RequestBody ProductoRequest datos) { // Recibe y valida el JSON.
        return catalogo.crearProducto(datos); // Crea el producto.
    } // Fin de crear.

    @PutMapping("/{id}") // PUT /api/productos/{id} (solo ADMIN).
    @SecurityRequirement(name = "bearerAuth") // Requiere token.
    @Operation(summary = "Editar producto (ADMIN)") // Swagger.
    public Producto actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest datos) { // Id de la URL y JSON.
        return catalogo.actualizarProducto(id, datos); // Actualiza el producto.
    } // Fin de actualizar.

    @DeleteMapping("/{id}") // DELETE /api/productos/{id} (solo ADMIN).
    @ResponseStatus(HttpStatus.NO_CONTENT) // Responde 204 sin cuerpo.
    @SecurityRequirement(name = "bearerAuth") // Requiere token.
    @Operation(summary = "Eliminar producto (ADMIN)") // Swagger.
    public void eliminar(@PathVariable Long id) { // Toma el id de la URL.
        catalogo.eliminarProducto(id); // Elimina el producto.
    } // Fin de eliminar.
} // Fin del controlador.
