package com.example.demo.dto; // Paquete de los DTO.

import jakarta.validation.constraints.Max; // Validacion: valor maximo.
import jakarta.validation.constraints.Min; // Validacion: valor minimo.
import jakarta.validation.constraints.NotBlank; // Validacion: no vacio.
import jakarta.validation.constraints.NotNull; // Validacion: no null.
import jakarta.validation.constraints.PositiveOrZero; // Validacion: >= 0.
import jakarta.validation.constraints.Size; // Validacion: largo.

// Datos para crear o editar un producto desde el panel de administracion.
public record ProductoRequest( // JSON de POST y PUT /api/productos.
        @NotBlank(message = "El nombre es obligatorio.") // Nombre obligatorio...
        @Size(max = 120, message = "El nombre es demasiado largo.") String nombre, // ...hasta 120 caracteres.
        @Size(max = 500, message = "La descripción admite hasta 500 caracteres.") String descripcion, // Descripcion opcional.
        @NotBlank(message = "La categoría es obligatoria.") // Categoria obligatoria...
        @Size(max = 60, message = "La categoría es demasiado larga.") String categoria, // ...hasta 60 caracteres.
        @NotNull(message = "El precio es obligatorio.") // Precio obligatorio...
        @PositiveOrZero(message = "El precio no puede ser negativo.") Double precio, // ...y no negativo.
        @Min(value = 0, message = "El descuento no puede ser negativo.") // Descuento minimo 0...
        @Max(value = 90, message = "El descuento máximo es 90 %.") Integer descuento, // ...maximo 90 (opcional).
        @NotNull(message = "El stock es obligatorio.") // Stock obligatorio...
        @Min(value = 0, message = "El stock no puede ser negativo.") Integer stock, // ...y no negativo.
        @Size(max = 40, message = "La unidad es demasiado larga.") String unidad, // Unidad de venta.
        @Size(max = 120, message = "El origen es demasiado largo.") String origen, // Origen.
        @Size(max = 500, message = "Las prácticas admiten hasta 500 caracteres.") String practicas, // Practicas.
        @Size(max = 500, message = "El impacto admite hasta 500 caracteres.") String impacto, // Impacto.
        @Size(max = 255, message = "La ruta de la imagen es demasiado larga.") String imagenUrl) { // Ruta de la imagen.
} // Fin del record.
