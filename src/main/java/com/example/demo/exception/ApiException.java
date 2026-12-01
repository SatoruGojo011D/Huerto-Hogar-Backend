package com.example.demo.exception; // Paquete del manejo de errores.

import org.springframework.http.HttpStatus; // Codigos HTTP (404, 409, 400...).

// Error de negocio con su codigo HTTP (404 no encontrado, 409 conflicto, 400 datos invalidos...).
// GlobalExceptionHandler lo convierte en {"error": "mensaje"}.
public class ApiException extends RuntimeException { // RuntimeException: no obliga a declarar "throws".

    private final HttpStatus status; // Codigo HTTP que se respondera.

    public ApiException(HttpStatus status, String mensaje) { // Constructor general.
        super(mensaje); // Guarda el mensaje en la excepcion (getMessage()).
        this.status = status; // Guarda el codigo HTTP.
    } // Fin del constructor.

    public HttpStatus getStatus() { // Devuelve el codigo HTTP.
        return status; // Valor guardado en el constructor.
    } // Fin de getStatus.

    public static ApiException noEncontrado(String mensaje) { // Atajo para un error 404.
        return new ApiException(HttpStatus.NOT_FOUND, mensaje); // 404 Not Found.
    } // Fin de noEncontrado.

    public static ApiException conflicto(String mensaje) { // Atajo para un error 409.
        return new ApiException(HttpStatus.CONFLICT, mensaje); // 409 Conflict (por ejemplo, correo repetido).
    } // Fin de conflicto.

    public static ApiException datosInvalidos(String mensaje) { // Atajo para un error 400.
        return new ApiException(HttpStatus.BAD_REQUEST, mensaje); // 400 Bad Request.
    } // Fin de datosInvalidos.
} // Fin de la clase.
