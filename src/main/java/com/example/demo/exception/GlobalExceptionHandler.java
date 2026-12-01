package com.example.demo.exception; // Paquete del manejo de errores.

import org.slf4j.Logger; // Interfaz para escribir mensajes en la consola.
import org.slf4j.LoggerFactory; // Crea el Logger.
import org.springframework.dao.DataIntegrityViolationException; // Error de la base de datos (valor unico repetido, etc.).
import org.springframework.http.HttpStatus; // Codigos HTTP.
import org.springframework.http.ResponseEntity; // Respuesta HTTP con codigo y cuerpo.
import org.springframework.http.converter.HttpMessageNotReadableException; // JSON mal formado.
import org.springframework.web.HttpRequestMethodNotSupportedException; // Metodo HTTP no permitido (ej. PATCH donde solo hay GET).
import org.springframework.web.bind.MethodArgumentNotValidException; // Fallo de una validacion @Valid.
import org.springframework.web.bind.annotation.ExceptionHandler; // Indica que excepcion maneja cada metodo.
import org.springframework.web.bind.annotation.RestControllerAdvice; // Aplica este manejador a todos los controladores.
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException; // Tipo invalido en la URL (ej. /api/productos/abc).
import org.springframework.web.servlet.resource.NoResourceFoundException; // Ruta que no existe.

import java.util.LinkedHashMap; // Mapa que conserva el orden de insercion.
import java.util.Map; // Interfaz de mapa clave-valor.

// Convierte los errores en respuestas JSON con el mismo formato: {"error": "mensaje"}.
// Las validaciones (@Valid) ademas devuelven "campos" con el mensaje de cada campo invalido.
@RestControllerAdvice // Spring llama a estos metodos cuando un controlador lanza una excepcion.
public class GlobalExceptionHandler { // Inicio de la clase.

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class); // Logger de esta clase.

    @ExceptionHandler(ApiException.class) // Maneja los errores de negocio propios.
    public ResponseEntity<Map<String, Object>> api(ApiException e) { // Recibe la excepcion lanzada.
        return respuesta(e.getStatus(), e.getMessage(), null); // Usa el codigo y el mensaje de la excepcion.
    } // Fin de api.

    @ExceptionHandler(MethodArgumentNotValidException.class) // Maneja los errores de validacion (@NotBlank, @Email...).
    public ResponseEntity<Map<String, Object>> validacion(MethodArgumentNotValidException e) { // Recibe todos los errores de campos.
        Map<String, String> campos = new LinkedHashMap<>(); // Mapa campo -> mensaje.
        e.getBindingResult().getFieldErrors().forEach(f -> campos.putIfAbsent(f.getField(), f.getDefaultMessage())); // Guarda el primer error de cada campo.
        String primero = campos.isEmpty() ? "Datos inválidos." : campos.values().iterator().next(); // Mensaje principal: el primer error.
        return respuesta(HttpStatus.BAD_REQUEST, primero, campos); // Responde 400 con el detalle de los campos.
    } // Fin de validacion.

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class}) // JSON roto o tipo incorrecto.
    public ResponseEntity<Map<String, Object>> formato(Exception e) { // Recibe cualquiera de las dos.
        return respuesta(HttpStatus.BAD_REQUEST, "El formato de los datos enviados no es válido.", null); // Responde 400.
    } // Fin de formato.

    @ExceptionHandler(DataIntegrityViolationException.class) // Restriccion de la base de datos violada.
    public ResponseEntity<Map<String, Object>> integridad(DataIntegrityViolationException e) { // Recibe el error de MySQL.
        return respuesta(HttpStatus.CONFLICT, "Los datos entran en conflicto con un registro existente.", null); // Responde 409.
    } // Fin de integridad.

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class) // Metodo HTTP no soportado en la ruta.
    public ResponseEntity<Map<String, Object>> metodo(HttpRequestMethodNotSupportedException e) { // Recibe el error.
        return respuesta(HttpStatus.METHOD_NOT_ALLOWED, "Método no permitido en esta ruta.", null); // Responde 405.
    } // Fin de metodo.

    @ExceptionHandler(NoResourceFoundException.class) // Ruta inexistente.
    public ResponseEntity<Map<String, Object>> rutaInexistente(NoResourceFoundException e) { // Recibe el error.
        return respuesta(HttpStatus.NOT_FOUND, "La ruta solicitada no existe.", null); // Responde 404.
    } // Fin de rutaInexistente.

    // Cualquier otro error: se registra en la consola y al cliente no se le muestran detalles internos.
    @ExceptionHandler(Exception.class) // Atrapa todo lo que no manejaron los metodos anteriores.
    public ResponseEntity<Map<String, Object>> generico(Exception e) { // Recibe el error inesperado.
        log.error("Error no controlado", e); // Imprime el error completo en la consola del servidor.
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error interno. Intenta nuevamente.", null); // Responde 500.
    } // Fin de generico.

    private static ResponseEntity<Map<String, Object>> respuesta(HttpStatus status, String mensaje, Map<String, String> campos) { // Arma la respuesta JSON.
        Map<String, Object> body = new LinkedHashMap<>(); // Cuerpo de la respuesta.
        body.put("error", mensaje); // Siempre incluye "error".
        if (campos != null && !campos.isEmpty()) body.put("campos", campos); // Solo incluye "campos" si hay errores de validacion.
        return ResponseEntity.status(status).body(body); // Devuelve el codigo HTTP con el JSON.
    } // Fin de respuesta.
} // Fin de la clase.
