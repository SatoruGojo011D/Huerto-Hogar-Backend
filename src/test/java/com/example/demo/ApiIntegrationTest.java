package com.example.demo; // Mismo paquete que la aplicacion.

import com.example.demo.model.Producto; // Entidad producto.
import com.example.demo.repository.ProductoRepository; // Para crear productos de prueba.
import com.fasterxml.jackson.databind.JsonNode; // Arbol JSON para leer respuestas.
import com.fasterxml.jackson.databind.ObjectMapper; // Convierte texto JSON en JsonNode.
import org.junit.jupiter.api.Test; // Marca un metodo como prueba.
import org.springframework.beans.factory.annotation.Autowired; // Inyeccion de dependencias en la prueba.
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc; // Configura MockMvc.
import org.springframework.boot.test.context.SpringBootTest; // Levanta la aplicacion completa para la prueba.
import org.springframework.http.MediaType; // application/json.
import org.springframework.test.web.servlet.MockMvc; // Simula peticiones HTTP sin abrir un puerto.
import org.springframework.test.web.servlet.ResultActions; // Resultado de una peticion simulada.

import static org.assertj.core.api.Assertions.assertThat; // Comprobaciones legibles: assertThat(x).isEqualTo(y).
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*; // get(), post(), put(), delete().
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath; // Revisa campos del JSON de respuesta.
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status; // Revisa el codigo HTTP.

// Pruebas de punta a punta de la API: login, roles, renovacion del token, registro, pedidos y stock.
// Usan H2 en memoria (src/test/resources/application.yml), asi no necesitan Docker. Se ejecutan con "mvn test".
@SpringBootTest // Arranca todo el backend (incluye DataInitializer y ProductoInitializer).
@AutoConfigureMockMvc // Crea el MockMvc con los filtros de seguridad incluidos.
class ApiIntegrationTest { // Clase de pruebas.

    @Autowired MockMvc mvc; // Cliente HTTP simulado.
    @Autowired ObjectMapper json; // Lector de JSON.
    @Autowired ProductoRepository productoRepository; // Repositorio para preparar datos.

    private JsonNode login(String usuario, String password) throws Exception { // Hace login y devuelve la respuesta como JSON.
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON) // POST /api/auth/login con JSON...
                        .content("{\"username\":\"" + usuario + "\",\"password\":\"" + password + "\"}")) // ...con usuario y clave.
                .andExpect(status().isOk()) // Debe responder 200.
                .andReturn().getResponse().getContentAsString(); // Lee el cuerpo como texto.
        return json.readTree(body); // Lo convierte en JsonNode.
    } // Fin de login.

    private String tokenAdmin() throws Exception { // Token de la cuenta admin.
        return login("admin", "admin123").get("token").asText(); // Campo "token" del login.
    } // Fin de tokenAdmin.

    private String tokenCliente() throws Exception { // Token de la cuenta cliente.
        return login("cliente@gmail.com", "cliente123").get("token").asText(); // Campo "token" del login.
    } // Fin de tokenCliente.

    private ResultActions crearProducto(String token) throws Exception { // Intenta crear un producto con (o sin) token.
        var req = post("/api/productos").contentType(MediaType.APPLICATION_JSON) // POST /api/productos...
                .content("{\"nombre\":\"Paltas Hass\",\"categoria\":\"Frutas Frescas\",\"precio\":2500,\"descuento\":0,\"stock\":5}"); // ...con un producto de ejemplo.
        if (token != null) req.header("Authorization", "Bearer " + token); // Agrega el token si se entrego.
        return mvc.perform(req); // Ejecuta la peticion.
    } // Fin de crearProducto.

    @Test // Prueba 1.
    void loginDevuelveTokenRolYRefresh() throws Exception { // El login entrega token, refresh y rol.
        JsonNode r = login("admin", "admin123"); // Login del admin.
        assertThat(r.get("rol").asText()).isEqualTo("ADMIN"); // El rol es ADMIN.
        assertThat(r.get("token").asText()).isNotBlank(); // Hay token de acceso.
        assertThat(r.get("refreshToken").asText()).isNotBlank(); // Hay token de renovacion.
        assertThat(r.get("usuario").has("password")).isFalse(); // La contraseña nunca se devuelve.
    } // Fin de la prueba.

    @Test // Prueba 2.
    void loginRespondeIgualSiElUsuarioNoExisteOSiLaClaveEsIncorrecta() throws Exception { // No se puede adivinar si un usuario existe.
        String noExiste = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON) // Login con usuario inexistente...
                        .content("{\"username\":\"nadie\",\"password\":\"x1234567\"}")) // ...
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString(); // ...responde 401.
        String claveMala = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON) // Login con clave incorrecta...
                        .content("{\"username\":\"admin\",\"password\":\"x1234567\"}")) // ...
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString(); // ...tambien 401.
        assertThat(noExiste).isEqualTo(claveMala); // Ambos mensajes son identicos.
    } // Fin de la prueba.

    @Test // Prueba 3.
    void elCatalogoEsPublico() throws Exception { // Ver el catalogo no requiere token.
        mvc.perform(get("/api/productos")).andExpect(status().isOk()); // Productos: 200 sin token.
        mvc.perform(get("/api/categorias")).andExpect(status().isOk()); // Categorias: 200 sin token.
    } // Fin de la prueba.

    @Test // Prueba 4.
    void soloAdminPuedeCrearProductos() throws Exception { // Permisos de escritura del catalogo.
        crearProducto(null).andExpect(status().isUnauthorized()); // Sin token: 401.
        crearProducto(tokenCliente()).andExpect(status().isForbidden()); // Con token USER: 403.
        crearProducto("token-falso").andExpect(status().isUnauthorized()); // Token invalido: 401.
        crearProducto(tokenAdmin()).andExpect(status().isCreated()).andExpect(jsonPath("$.nombre").value("Paltas Hass")); // Con token ADMIN: 201.
    } // Fin de la prueba.

    @Test // Prueba 5.
    void validaLosDatosDelProducto() throws Exception { // Las validaciones devuelven el detalle por campo.
        mvc.perform(post("/api/productos").header("Authorization", "Bearer " + tokenAdmin()) // POST como admin...
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"\",\"precio\":-1,\"stock\":0,\"categoria\":\"X\"}")) // ...con nombre vacio y precio negativo.
                .andExpect(status().isBadRequest()) // Responde 400.
                .andExpect(jsonPath("$.campos.nombre").exists()) // Informa el error del nombre.
                .andExpect(jsonPath("$.campos.precio").exists()); // Informa el error del precio.
    } // Fin de la prueba.

    @Test // Prueba 6.
    void refreshEntregaUnTokenNuevoYNoAceptaUnTokenDeAcceso() throws Exception { // Funcionamiento del refresh.
        JsonNode r = login("admin", "admin123"); // Login del admin.
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON) // Refresh con el refreshToken...
                        .content("{\"refreshToken\":\"" + r.get("refreshToken").asText() + "\"}")) // ...
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty()).andExpect(jsonPath("$.rol").value("ADMIN")); // ...entrega un token nuevo.
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON) // Refresh con el token de ACCESO...
                        .content("{\"refreshToken\":\"" + r.get("token").asText() + "\"}")) // ...
                .andExpect(status().isUnauthorized()); // ...se rechaza con 401.
        // El token de renovacion no sirve para llamar a la API.
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + r.get("refreshToken").asText())) // Usa el refreshToken como Bearer...
                .andExpect(status().isUnauthorized()); // ...se rechaza con 401.
    } // Fin de la prueba.

    @Test // Prueba 7.
    void registroCreaUnClienteYRechazaCorreoRepetido() throws Exception { // Registro publico.
        String body = "{\"nombre\":\"Ana Soto\",\"correo\":\"ana.soto@gmail.com\",\"password\":\"Clave1234\",\"telefono\":\"912345678\",\"direccion\":\"Los Olmos 123\"}"; // Datos del registro.
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(body)) // Primer registro...
                .andExpect(status().isCreated()).andExpect(jsonPath("$.rol").value("USER")).andExpect(jsonPath("$.telefono").value("912345678")); // ...201 con rol USER.
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(body)) // Mismo correo otra vez...
                .andExpect(status().isConflict()); // ...409.
        assertThat(login("ana.soto@gmail.com", "Clave1234").get("rol").asText()).isEqualTo("USER"); // La cuenta nueva puede iniciar sesion.
    } // Fin de la prueba.

    @Test // Prueba 8.
    void elPedidoCalculaTotalesEnElServidorYDescuentaStock() throws Exception { // Calculos y stock del checkout.
        Producto p = new Producto(); // Producto de prueba...
        p.setNombre("Tomates"); // ...nombre...
        p.setCategoria("Verduras Orgánicas"); // ...categoria...
        p.setPrecio(1000.0); // ...precio $1.000...
        p.setDescuento(10); // ...10 % de descuento...
        p.setStock(5); // ...5 unidades.
        p = productoRepository.save(p); // Lo guarda y obtiene su id.

        String pedido = "{\"items\":[{\"productoId\":" + p.getId() + ",\"cantidad\":3}],\"nombre\":\"Ana\",\"apellidos\":\"Soto\"," // Pedido de 3 unidades...
                + "\"correo\":\"ana@gmail.com\",\"calle\":\"Los Olmos 123\",\"region\":\"Región de Valparaíso\",\"comuna\":\"Quilpué\"}"; // ...con datos de despacho.
        mvc.perform(post("/api/pedidos").header("Authorization", "Bearer " + tokenCliente()) // Compra como cliente...
                        .contentType(MediaType.APPLICATION_JSON).content(pedido)) // ...
                .andExpect(status().isCreated()) // ...201.
                .andExpect(jsonPath("$.subtotal").value(2700))   // 3 x 900 (10 % de descuento)
                .andExpect(jsonPath("$.iva").value(513))          // 19 % de 2700
                .andExpect(jsonPath("$.despacho").value(2990))    // bajo $25.000
                .andExpect(jsonPath("$.total").value(6203)) // 2700 + 513 + 2990.
                .andExpect(jsonPath("$.usuarioId").isNumber()); // Quedo asociado a la cuenta.
        assertThat(productoRepository.findById(p.getId()).orElseThrow().getStock()).isEqualTo(2); // El stock bajo de 5 a 2.

        // Ya no alcanza el stock: no se guarda nada y el stock no cambia.
        mvc.perform(post("/api/pedidos").contentType(MediaType.APPLICATION_JSON).content(pedido)) // Otra compra de 3 (quedan 2)...
                .andExpect(status().isConflict()); // ...409.
        assertThat(productoRepository.findById(p.getId()).orElseThrow().getStock()).isEqualTo(2); // El stock sigue en 2.

        mvc.perform(get("/api/pedidos/mis-pedidos").header("Authorization", "Bearer " + tokenCliente())) // Mis pedidos del cliente...
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].items[0].nombre").value("Tomates")); // ...incluye la compra.
    } // Fin de la prueba.

    @Test // Prueba 12.
    void laBoletaLaVeSuDuenoYElAdminPeroNoOtroCliente() throws Exception { // Detalle de boleta por codigo.
        Producto p = new Producto(); // Producto de prueba...
        p.setNombre("Lechugas"); // ...nombre...
        p.setCategoria("Verduras Orgánicas"); // ...categoria...
        p.setPrecio(800.0); // ...precio...
        p.setDescuento(0); // ...sin descuento...
        p.setStock(10); // ...stock.
        p = productoRepository.save(p); // Lo guarda.

        String pedido = "{\"items\":[{\"productoId\":" + p.getId() + ",\"cantidad\":2}],\"nombre\":\"Juan\",\"apellidos\":\"Pérez\"," // Pedido de 2 lechugas...
                + "\"correo\":\"cliente@gmail.com\",\"calle\":\"Av. Las Flores 123\",\"region\":\"Región Metropolitana\",\"comuna\":\"Santiago\"}"; // ...con despacho.
        String creado = mvc.perform(post("/api/pedidos").header("Authorization", "Bearer " + tokenCliente()) // Compra como cliente...
                        .contentType(MediaType.APPLICATION_JSON).content(pedido)) // ...
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(); // ...201.
        String codigo = json.readTree(creado).get("codigo").asText(); // Codigo HH-NNNNN de la boleta.

        mvc.perform(get("/api/pedidos/boleta/" + codigo).header("Authorization", "Bearer " + tokenCliente())) // El dueño la ve...
                .andExpect(status().isOk()) // ...200...
                .andExpect(jsonPath("$.codigo").value(codigo)) // ...con su codigo...
                .andExpect(jsonPath("$.items[0].nombre").value("Lechugas")) // ...sus productos...
                .andExpect(jsonPath("$.total").isNumber()); // ...y el total.
        mvc.perform(get("/api/pedidos/boleta/" + codigo.toLowerCase()).header("Authorization", "Bearer " + tokenAdmin())) // El admin la ve (en minusculas tambien)...
                .andExpect(status().isOk()); // ...200.

        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON) // Otro cliente se registra...
                .content("{\"nombre\":\"Pedro Rojas\",\"correo\":\"pedro.rojas@gmail.com\",\"password\":\"Clave1234\"}")) // ...
                .andExpect(status().isCreated()); // ...201.
        String tokenOtro = login("pedro.rojas@gmail.com", "Clave1234").get("token").asText(); // Su token.
        mvc.perform(get("/api/pedidos/boleta/" + codigo).header("Authorization", "Bearer " + tokenOtro)) // Intenta ver una boleta ajena...
                .andExpect(status().isNotFound()); // ...404, como si no existiera.
        mvc.perform(get("/api/pedidos/boleta/" + codigo)) // Sin token...
                .andExpect(status().isUnauthorized()); // ...401.
    } // Fin de la prueba.

    @Test // Prueba 9.
    void soloAdminVeTodosLosPedidosYUsuarios() throws Exception { // Permisos del panel.
        mvc.perform(get("/api/pedidos").header("Authorization", "Bearer " + tokenCliente())).andExpect(status().isForbidden()); // USER no ve todos los pedidos: 403.
        mvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + tokenCliente())).andExpect(status().isForbidden()); // USER no ve los usuarios: 403.
        mvc.perform(get("/api/pedidos").header("Authorization", "Bearer " + tokenAdmin())).andExpect(status().isOk()); // ADMIN si: 200.
        mvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + tokenAdmin())).andExpect(status().isOk()) // ADMIN ve los usuarios...
                .andExpect(jsonPath("$[0].password").doesNotExist()); // ...sin contraseñas.
        mvc.perform(get("/api/reportes/resumen").header("Authorization", "Bearer " + tokenAdmin())).andExpect(status().isOk()); // ADMIN ve los reportes.
    } // Fin de la prueba.

    @Test // Prueba 10.
    void swaggerEsPublico() throws Exception { // La documentacion no requiere token.
        mvc.perform(get("/v3/api-docs/1-completa")).andExpect(status().isOk()) // 200 sin token.
                .andExpect(jsonPath("$.paths['/api/usuarios/me'].get.tags[0]").value("Usuarios")) // Mi perfil va en "Usuarios"...
                .andExpect(jsonPath("$.paths['/api/auth/registro'].post.tags").value(org.hamcrest.Matchers.hasItem("Usuarios"))) // ...igual que el registro del cliente...
                .andExpect(jsonPath("$.paths['/api/usuarios'].get.tags[0]").value("Administración de usuarios")); // ...y la gestion, en su grupo aparte.
    } // Fin de la prueba.

    @Test // Prueba 11.
    void swaggerSeparaLosEndpointsPorRol() throws Exception { // Cada grupo de Swagger muestra solo lo de su rol.
        mvc.perform(get("/v3/api-docs/2-publico")).andExpect(status().isOk()) // Grupo publico:
                .andExpect(jsonPath("$.paths['/api/auth/login'].post").exists()) // tiene el login,
                .andExpect(jsonPath("$.paths['/api/productos'].get").exists()) // ver productos,
                .andExpect(jsonPath("$.paths['/api/productos'].post").doesNotExist()) // pero no crear productos,
                .andExpect(jsonPath("$.paths['/api/usuarios/me']").doesNotExist()); // ni el perfil.
        mvc.perform(get("/v3/api-docs/3-cliente")).andExpect(status().isOk()) // Grupo cliente:
                .andExpect(jsonPath("$.paths['/api/pedidos/mis-pedidos'].get").exists()) // tiene sus pedidos,
                .andExpect(jsonPath("$.paths['/api/usuarios/me'].put").exists()) // su perfil,
                .andExpect(jsonPath("$.paths['/api/usuarios']").doesNotExist()) // pero no administra usuarios,
                .andExpect(jsonPath("$.paths['/api/reportes/resumen']").doesNotExist()); // ni ve reportes.
        mvc.perform(get("/v3/api-docs/4-admin")).andExpect(status().isOk()) // Grupo administrador:
                .andExpect(jsonPath("$.paths['/api/auth/login'].post").exists()) // tiene el login,
                .andExpect(jsonPath("$.paths['/api/productos'].post").exists()) // crear productos,
                .andExpect(jsonPath("$.paths['/api/productos'].get").doesNotExist()) // (ver productos es publico),
                .andExpect(jsonPath("$.paths['/api/usuarios'].get").exists()) // administrar usuarios,
                .andExpect(jsonPath("$.paths['/api/reportes/resumen'].get").exists()) // reportes,
                .andExpect(jsonPath("$.paths['/api/pedidos/mis-pedidos']").doesNotExist()); // y no lo exclusivo del cliente.
    } // Fin de la prueba.
} // Fin de la clase de pruebas.
