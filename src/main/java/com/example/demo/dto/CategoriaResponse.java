package com.example.demo.dto; // Paquete de los DTO.

// Categoria que se devuelve al frontend, con la cantidad de productos que tiene.
public record CategoriaResponse(Long id, String nombre, String descripcion, long cantidadProductos) { // id, nombre, descripcion y total de productos.
} // Fin del record.
