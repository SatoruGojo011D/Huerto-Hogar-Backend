package com.example.demo.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

// Datos del checkout. El servidor calcula los precios, el IVA, el despacho y descuenta el stock.
public record PedidoRequest(
        @NotEmpty(message = "El carrito está vacío.") @Valid List<ItemPedidoRequest> items,
        @NotBlank(message = "Ingresa tu nombre.") @Size(max = 60) String nombre,
        @NotBlank(message = "Ingresa tus apellidos.") @Size(max = 60) String apellidos,
        @NotBlank(message = "Ingresa tu correo.") @Email(message = "Ingresa un correo válido.") @Size(max = 120) String correo,
        @NotBlank(message = "Ingresa la calle y número.") @Size(max = 150) String calle,
        @Size(max = 30) String departamento,
        @NotBlank(message = "Selecciona una región.") @Size(max = 80) String region,
        @NotBlank(message = "Selecciona una comuna.") @Size(max = 80) String comuna,
        @Size(max = 300, message = "Las indicaciones admiten hasta 300 caracteres.") String indicaciones,
        @Size(max = 40) String fechaEntrega) {
}
