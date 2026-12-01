package com.example.demo.dto; // Paquete de los DTO.

import jakarta.validation.constraints.NotBlank; // Validacion: no puede ser null ni vacio.
import jakarta.validation.constraints.Size; // Validacion: largo maximo/minimo.

// Datos para crear o renombrar una categoria (POST y PUT /api/categorias).
public record CategoriaRequest( // JSON que envia el panel de administracion.
        @NotBlank(message = "El nombre de la categoría es obligatorio.") // Obligatorio.
        @Size(max = 60, message = "El nombre admite hasta 60 caracteres.") String nombre, // Nombre de la categoria.
        @Size(max = 300, message = "La descripción admite hasta 300 caracteres.") String descripcion) { // Descripcion opcional.
} // Fin del record.
