package com.example.demo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

// Datos para crear o editar un producto desde el panel de administracion.
public record ProductoRequest(
        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 120, message = "El nombre es demasiado largo.") String nombre,
        @Size(max = 500, message = "La descripción admite hasta 500 caracteres.") String descripcion,
        @NotBlank(message = "La categoría es obligatoria.")
        @Size(max = 60, message = "La categoría es demasiado larga.") String categoria,
        @NotNull(message = "El precio es obligatorio.")
        @PositiveOrZero(message = "El precio no puede ser negativo.") Double precio,
        @Min(value = 0, message = "El descuento no puede ser negativo.")
        @Max(value = 90, message = "El descuento máximo es 90 %.") Integer descuento,
        @NotNull(message = "El stock es obligatorio.")
        @Min(value = 0, message = "El stock no puede ser negativo.") Integer stock,
        @Size(max = 40, message = "La unidad es demasiado larga.") String unidad,
        @Size(max = 120, message = "El origen es demasiado largo.") String origen,
        @Size(max = 500, message = "Las prácticas admiten hasta 500 caracteres.") String practicas,
        @Size(max = 500, message = "El impacto admite hasta 500 caracteres.") String impacto,
        @Size(max = 255, message = "La ruta de la imagen es demasiado larga.") String imagenUrl) {
}
