package com.example.demo.controller; // Paquete de los controladores REST.

import com.example.demo.dto.CategoriaRequest; // Datos de entrada de una categoria.
import com.example.demo.dto.CategoriaResponse; // Datos de salida de una categoria.
import com.example.demo.service.CatalogoService; // Logica del catalogo.
import io.swagger.v3.oas.annotations.Operation; // Documentacion del endpoint.
import io.swagger.v3.oas.annotations.security.SecurityRequirement; // Candado en Swagger.
import io.swagger.v3.oas.annotations.tags.Tag; // Grupo en Swagger.
import jakarta.validation.Valid; // Activa las validaciones.
import org.springframework.http.HttpStatus; // Codigos HTTP.
import org.springframework.web.bind.annotation.*; // Anotaciones web.

import java.util.List; // Lista.

@RestController // Clase que responde JSON.
@RequestMapping("/api/categorias") // Rutas bajo /api/categorias.
@Tag(name = "Categorías", description = "Categorías del catálogo. Ver es público; administrar requiere rol ADMIN") // Grupo en Swagger.
public class CategoriaController { // Inicio del controlador.

    private final CatalogoService catalogo; // Servicio del catalogo.

    public CategoriaController(CatalogoService catalogo) { // Spring inyecta el servicio.
        this.catalogo = catalogo; // Lo guarda.
    } // Fin del constructor.

    @GetMapping // GET /api/categorias (publico).
    @Operation(summary = "Listar categorías con su cantidad de productos") // Swagger.
    public List<CategoriaResponse> listar() { // Devuelve todas las categorias.
        return catalogo.listarCategorias(); // Delega en el servicio.
    } // Fin de listar.

    @PostMapping // POST /api/categorias (solo ADMIN).
    @ResponseStatus(HttpStatus.CREATED) // Responde 201.
    @SecurityRequirement(name = "bearerAuth") // Requiere token.
    @Operation(summary = "Crear categoría (ADMIN)") // Swagger.
    public CategoriaResponse crear(@Valid @RequestBody CategoriaRequest datos) { // Recibe y valida el JSON.
        return catalogo.crearCategoria(datos); // Crea la categoria.
    } // Fin de crear.

    @PutMapping("/{id}") // PUT /api/categorias/{id} (solo ADMIN).
    @SecurityRequirement(name = "bearerAuth") // Requiere token.
    @Operation(summary = "Renombrar categoría (ADMIN)", description = "También actualiza la categoría de sus productos.") // Swagger.
    public CategoriaResponse actualizar(@PathVariable Long id, @Valid @RequestBody CategoriaRequest datos) { // Toma el id de la URL y el JSON.
        return catalogo.actualizarCategoria(id, datos); // Renombra la categoria y sus productos.
    } // Fin de actualizar.

    @DeleteMapping("/{id}") // DELETE /api/categorias/{id} (solo ADMIN).
    @ResponseStatus(HttpStatus.NO_CONTENT) // Responde 204 sin cuerpo.
    @SecurityRequirement(name = "bearerAuth") // Requiere token.
    @Operation(summary = "Eliminar categoría (ADMIN)", description = "Responde 409 si la categoría tiene productos.") // Swagger.
    public void eliminar(@PathVariable Long id) { // Toma el id de la URL.
        catalogo.eliminarCategoria(id); // Elimina (o lanza 409 si tiene productos).
    } // Fin de eliminar.
} // Fin del controlador.
