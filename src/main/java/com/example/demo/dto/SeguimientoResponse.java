package com.example.demo.dto;

import java.time.LocalDateTime;

// Consulta publica por codigo: solo muestra el estado, no los datos personales del cliente.
public record SeguimientoResponse(String codigo, int estado, String estadoNombre, LocalDateTime fecha, String fechaEntrega) {
}
