package com.example.demo.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

// Configuracion de Swagger (http://localhost:8080/swagger-ui.html).
// Declara el esquema "bearerAuth" para que el boton "Authorize" permita pegar el token JWT.
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "API HuertoHogar",
        version = "2.0",
        description = """
                API REST de la tienda HuertoHogar (Spring Boot + JWT + MySQL).

                **Cómo probar endpoints protegidos:** 1) ejecuta `POST /api/auth/login` con `admin` / `admin123`; \
                2) copia el campo `token`; 3) presiona **Authorize** y pégalo.

                **Roles:** `ADMIN` administra productos, categorías, pedidos, usuarios y reportes. \
                `USER` (cliente) compra, ve sus pedidos y edita su perfil. Ver el catálogo, registrarse, \
                comprar sin cuenta y rastrear un pedido son públicos.

                **Renovación:** el token de acceso dura 1 hora; con `refreshToken` se pide uno nuevo en `POST /api/auth/refresh`."""))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
