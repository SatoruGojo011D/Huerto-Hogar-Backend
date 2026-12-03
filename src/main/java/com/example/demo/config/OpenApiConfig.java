package com.example.demo.config; // Paquete de configuracion.

import io.swagger.v3.oas.annotations.OpenAPIDefinition; // Datos generales de la documentacion.
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType; // Tipos de seguridad (HTTP, API key...).
import io.swagger.v3.oas.annotations.info.Info; // Titulo, version y descripcion.
import io.swagger.v3.oas.annotations.security.SecurityScheme; // Define un esquema de seguridad.
import io.swagger.v3.oas.models.Operation; // Un endpoint (metodo + ruta) dentro de la especificacion.
import io.swagger.v3.oas.models.PathItem; // Una ruta con sus metodos (GET, POST...).
import org.springdoc.core.models.GroupedOpenApi; // Grupo de Swagger: una vista con solo algunos endpoints.
import org.springframework.context.annotation.Bean; // Metodo que crea un objeto administrado por Spring.
import org.springframework.context.annotation.Configuration; // Marca la clase como configuracion.

import java.util.HashSet; // Conjunto sin repetidos.
import java.util.Map; // Mapa clave-valor.
import java.util.Set; // Interfaz de conjunto.
import java.util.function.Predicate; // Funcion que responde true o false.

// Configuracion de Swagger (http://localhost:8080/swagger-ui.html).
// Declara el esquema "bearerAuth" para que el boton "Authorize" permita pegar el token JWT.
// Ademas separa los endpoints por rol en grupos que se eligen en el selector "Select a definition" (arriba a la derecha):
//   1. API completa  2. Publico (sin token)  3. Cliente (rol USER)  4. Administrador (rol ADMIN).
// La clasificacion usa las mismas reglas que SecurityConfig, asi lo que muestra Swagger coincide con lo que el backend permite.
@Configuration // Spring lee esta clase al arrancar.
@OpenAPIDefinition(info = @Info( // Informacion que aparece arriba en Swagger.
        title = "API HuertoHogar", // Titulo.
        version = "2.0", // Version de la API.
        description = """
                API REST de la tienda HuertoHogar (Spring Boot + JWT + MySQL).

                **Vistas por rol:** en el selector **Select a definition** (arriba a la derecha) elige \
                *Público*, *Cliente (rol USER)* o *Administrador (rol ADMIN)* para ver solo los endpoints de ese rol.

                **Cómo probar endpoints protegidos:** 1) ejecuta `POST /api/auth/login` (admin: `admin` / `admin123`; \
                cliente: `cliente@gmail.com` / `cliente123`); 2) copia el campo `token`; 3) presiona **Authorize** y pégalo.

                **Roles:** `ADMIN` administra productos, categorías, pedidos, usuarios y reportes. \
                `USER` (cliente) compra, ve sus pedidos y edita su perfil. Ver el catálogo, registrarse, \
                comprar sin cuenta y rastrear un pedido son públicos.

                **Renovación:** el token de acceso dura 24 horas; con `refreshToken` se pide uno nuevo en `POST /api/auth/refresh`.""")) // Texto de ayuda (bloque de texto Java, admite Markdown).
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT") // Esquema "Authorization: Bearer <token>"; los endpoints lo usan con @SecurityRequirement.
public class OpenApiConfig { // Inicio de la clase.

    // Quien puede llamar a un endpoint, segun SecurityConfig.
    enum Acceso { PUBLICO, AUTENTICADO, ADMIN } // PUBLICO: sin token. AUTENTICADO: cualquier rol con token. ADMIN: solo administrador.

    @Bean // Grupo 1: todos los endpoints (la vista que se abre por defecto).
    public GroupedOpenApi apiCompleta() { // Crea el grupo.
        return GroupedOpenApi.builder() // Empieza a construir el grupo.
                .group("1-completa") // Id del grupo (va en la URL /v3/api-docs/1-completa; el numero fija el orden).
                .displayName("1. API completa") // Nombre que se ve en el selector.
                .pathsToMatch("/api/**") // Incluye todas las rutas de la API.
                .build(); // Construye el grupo.
    } // Fin de apiCompleta.

    @Bean // Grupo 2: lo que se puede usar sin iniciar sesion.
    public GroupedOpenApi apiPublica() { // Crea el grupo.
        return grupoFiltrado("2-publico", "2. Público (sin token)", // Id y nombre visible...
                (metodo, ruta) -> clasificar(metodo, ruta) == Acceso.PUBLICO); // ...solo endpoints publicos.
    } // Fin de apiPublica.

    @Bean // Grupo 3: todo lo que puede usar un cliente con su token (lo publico mas lo de su cuenta).
    public GroupedOpenApi apiCliente() { // Crea el grupo.
        return grupoFiltrado("3-cliente", "3. Cliente (rol USER)", // Id y nombre visible...
                (metodo, ruta) -> clasificar(metodo, ruta) != Acceso.ADMIN); // ...todo menos lo exclusivo del administrador.
    } // Fin de apiCliente.

    @Bean // Grupo 4: lo exclusivo del administrador, mas la autenticacion para obtener su token.
    public GroupedOpenApi apiAdmin() { // Crea el grupo.
        return grupoFiltrado("4-admin", "4. Administrador (rol ADMIN)", // Id y nombre visible...
                (metodo, ruta) -> clasificar(metodo, ruta) == Acceso.ADMIN || ruta.startsWith("/api/auth") // ...endpoints ADMIN, login...
                        || ruta.startsWith("/api/pedidos/boleta")); // ...y el detalle de boleta (el admin ve cualquiera).
    } // Fin de apiAdmin.

    // Arma un grupo que deja solo los endpoints (metodo + ruta) que cumplen el filtro.
    private static GroupedOpenApi grupoFiltrado(String id, String nombre, Filtro filtro) { // id = URL, nombre = selector.
        return GroupedOpenApi.builder() // Empieza a construir el grupo.
                .group(id) // Id del grupo.
                .displayName(nombre) // Nombre visible.
                .pathsToMatch("/api/**") // Parte de todas las rutas de la API...
                .addOpenApiCustomizer(openApi -> { // ...y luego quita las que no corresponden al rol.
                    if (openApi.getPaths() == null) return; // Sin rutas no hay nada que filtrar.
                    openApi.getPaths().entrySet().removeIf(entrada -> { // Recorre cada ruta.
                        PathItem item = entrada.getValue(); // Metodos de esa ruta.
                        for (Map.Entry<PathItem.HttpMethod, Operation> op : item.readOperationsMap().entrySet()) { // Cada metodo (GET, POST...).
                            if (!filtro.incluye(op.getKey().name(), entrada.getKey())) item.operation(op.getKey(), null); // Quita el metodo si no es del rol.
                        } // Fin del for.
                        return item.readOperations().isEmpty(); // Si la ruta quedo sin metodos, se elimina completa.
                    }); // Fin de removeIf.
                    if (openApi.getTags() != null) { // Quita los grupos de Swagger (tags) que quedaron vacios.
                        Set<String> usados = new HashSet<>(); // Tags que siguen teniendo endpoints.
                        openApi.getPaths().values().forEach(item -> item.readOperations() // Recorre los endpoints que quedaron...
                                .forEach(op -> { if (op.getTags() != null) usados.addAll(op.getTags()); })); // ...y anota sus tags.
                        openApi.getTags().removeIf(tag -> !usados.contains(tag.getName())); // Elimina los tags sin endpoints.
                    } // Fin del if.
                }) // Fin del customizer.
                .build(); // Construye el grupo.
    } // Fin de grupoFiltrado.

    // Clasifica un endpoint igual que las reglas de SecurityConfig (mismo orden: gana la primera que coincide).
    static Acceso clasificar(String metodo, String ruta) { // metodo = "GET", "POST"...; ruta = "/api/productos/{id}"...
        boolean get = metodo.equals("GET"); // true si es una lectura.
        boolean post = metodo.equals("POST"); // true si es una creacion.
        if (post && (ruta.equals("/api/auth/login") || ruta.equals("/api/auth/registro") || ruta.equals("/api/auth/refresh"))) return Acceso.PUBLICO; // Login, registro y refresh.
        if (get && (ruta.startsWith("/api/productos") || ruta.startsWith("/api/categorias"))) return Acceso.PUBLICO; // Ver el catalogo.
        if (ruta.startsWith("/api/productos") || ruta.startsWith("/api/categorias")) return Acceso.ADMIN; // Modificar el catalogo.
        if (post && ruta.equals("/api/pedidos")) return Acceso.PUBLICO; // Comprar (con o sin cuenta).
        if (get && ruta.startsWith("/api/pedidos/seguimiento")) return Acceso.PUBLICO; // Seguimiento por codigo.
        if (get && ruta.equals("/api/pedidos/mis-pedidos")) return Acceso.AUTENTICADO; // Mis pedidos.
        if (get && ruta.startsWith("/api/pedidos/boleta")) return Acceso.AUTENTICADO; // Detalle de boleta (propia o de admin).
        if (ruta.startsWith("/api/pedidos") || ruta.startsWith("/api/reportes")) return Acceso.ADMIN; // Todos los pedidos y reportes.
        if (ruta.equals("/api/usuarios/me")) return Acceso.AUTENTICADO; // Mi perfil.
        if (ruta.startsWith("/api/usuarios")) return Acceso.ADMIN; // Administrar usuarios.
        return Acceso.AUTENTICADO; // Cualquier otra ruta (por ejemplo /api/auth/me) requiere token de cualquier rol.
    } // Fin de clasificar.

    @FunctionalInterface // Interfaz de un solo metodo, se usa con lambdas.
    interface Filtro { // Decide si un endpoint entra en el grupo.
        boolean incluye(String metodo, String ruta); // true si el endpoint (metodo + ruta) pertenece al grupo.
    } // Fin de Filtro.
} // Fin de la clase.
