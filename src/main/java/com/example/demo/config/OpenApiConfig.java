package com.example.demo.config; // Paquete de configuracion.

import io.swagger.v3.oas.annotations.OpenAPIDefinition; // Datos generales de la documentacion.
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType; // Tipos de seguridad (HTTP, API key...).
import io.swagger.v3.oas.annotations.info.Info; // Titulo, version y descripcion.
import io.swagger.v3.oas.annotations.security.SecurityScheme; // Define un esquema de seguridad.
import org.springframework.context.annotation.Configuration; // Marca la clase como configuracion.

// Configuracion de Swagger (http://localhost:8080/swagger-ui.html).
// Declara el esquema "bearerAuth" para que el boton "Authorize" permita pegar el token JWT.
@Configuration // Spring lee esta clase al arrancar.
@OpenAPIDefinition(info = @Info( // Informacion que aparece arriba en Swagger.
        title = "API HuertoHogar", // Titulo.
        version = "2.0", // Version de la API.
        description = """
                API REST de la tienda HuertoHogar (Spring Boot + JWT + MySQL).

                **Cómo probar endpoints protegidos:** 1) ejecuta `POST /api/auth/login` con `admin` / `admin123`; \
                2) copia el campo `token`; 3) presiona **Authorize** y pégalo.

                **Roles:** `ADMIN` administra productos, categorías, pedidos, usuarios y reportes. \
                `USER` (cliente) compra, ve sus pedidos y edita su perfil. Ver el catálogo, registrarse, \
                comprar sin cuenta y rastrear un pedido son públicos.

                **Renovación:** el token de acceso dura 1 hora; con `refreshToken` se pide uno nuevo en `POST /api/auth/refresh`.""")) // Texto de ayuda (bloque de texto Java, admite Markdown).
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT") // Esquema "Authorization: Bearer <token>"; los endpoints lo usan con @SecurityRequirement.
public class OpenApiConfig { // Clase vacia: solo sirve para llevar las anotaciones.
} // Fin de la clase.
