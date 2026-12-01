package com.example.demo.dto; // Paquete de los DTO.

import jakarta.validation.Valid; // Valida tambien cada elemento de la lista.
import jakarta.validation.constraints.Email; // Validacion: formato de correo.
import jakarta.validation.constraints.NotBlank; // Validacion: no vacio.
import jakarta.validation.constraints.NotEmpty; // Validacion: lista con al menos un elemento.
import jakarta.validation.constraints.Size; // Validacion: largo maximo.

import java.util.List; // Lista de items.

// Datos del checkout. El servidor calcula los precios, el IVA, el despacho y descuenta el stock.
public record PedidoRequest( // JSON de POST /api/pedidos.
        @NotEmpty(message = "El carrito está vacío.") @Valid List<ItemPedidoRequest> items, // Productos del carrito (al menos uno).
        @NotBlank(message = "Ingresa tu nombre.") @Size(max = 60) String nombre, // Nombre del cliente.
        @NotBlank(message = "Ingresa tus apellidos.") @Size(max = 60) String apellidos, // Apellidos del cliente.
        @NotBlank(message = "Ingresa tu correo.") @Email(message = "Ingresa un correo válido.") @Size(max = 120) String correo, // Correo del cliente.
        @NotBlank(message = "Ingresa la calle y número.") @Size(max = 150) String calle, // Calle y numero.
        @Size(max = 30) String departamento, // Departamento (opcional).
        @NotBlank(message = "Selecciona una región.") @Size(max = 80) String region, // Region.
        @NotBlank(message = "Selecciona una comuna.") @Size(max = 80) String comuna, // Comuna.
        @Size(max = 300, message = "Las indicaciones admiten hasta 300 caracteres.") String indicaciones, // Indicaciones (opcional).
        @Size(max = 40) String fechaEntrega) { // Fecha de entrega elegida (opcional).
} // Fin del record.
