package com.example.demo.dto; // Paquete de los DTO.

import java.time.LocalDateTime; // Fecha y hora.

// Consulta publica por codigo: solo muestra el estado, no los datos personales del cliente.
public record SeguimientoResponse(String codigo, int estado, String estadoNombre, LocalDateTime fecha, String fechaEntrega) { // Codigo, estado (numero y texto), fecha de compra y de entrega.
} // Fin del record.
