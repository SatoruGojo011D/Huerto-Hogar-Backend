package com.example.demo.controller;

import com.example.demo.dto.ProductoRequest;
import com.example.demo.model.Producto;
import com.example.demo.service.CatalogoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/productos")
@Tag(name = "Productos", description = "Catálogo. Ver es público; crear, editar y eliminar requiere rol ADMIN")
public class ProductoController {

    private final CatalogoService catalogo;

    public ProductoController(CatalogoService catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping
    @Operation(summary = "Listar productos", description = "Opcionalmente filtra por categoría (?categoria=Frutas Frescas).")
    public List<Producto> listar(@RequestParam(required = false) String categoria) {
        return catalogo.listarProductos(categoria);
    }

    @GetMapping("/stock-critico")
    @Operation(summary = "Productos con stock crítico", description = "Productos con " + CatalogoService.STOCK_CRITICO + " unidades o menos.")
    public List<Producto> stockCritico() {
        return catalogo.productosConStockCritico();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un producto")
    public Producto obtener(@PathVariable Long id) {
        return catalogo.obtenerProducto(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Crear producto (ADMIN)")
    public Producto crear(@Valid @RequestBody ProductoRequest datos) {
        return catalogo.crearProducto(datos);
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Editar producto (ADMIN)")
    public Producto actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest datos) {
        return catalogo.actualizarProducto(id, datos);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Eliminar producto (ADMIN)")
    public void eliminar(@PathVariable Long id) {
        catalogo.eliminarProducto(id);
    }
}
