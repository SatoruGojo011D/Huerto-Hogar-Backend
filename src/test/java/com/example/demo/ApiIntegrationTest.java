package com.example.demo;

import com.example.demo.model.Producto;
import com.example.demo.repository.ProductoRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Pruebas de punta a punta de la API: login, roles, renovacion del token, registro, pedidos y stock.
@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired ProductoRepository productoRepository;

    private JsonNode login(String usuario, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + usuario + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body);
    }

    private String tokenAdmin() throws Exception {
        return login("admin", "admin123").get("token").asText();
    }

    private String tokenCliente() throws Exception {
        return login("cliente@gmail.com", "cliente123").get("token").asText();
    }

    private ResultActions crearProducto(String token) throws Exception {
        var req = post("/api/productos").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Paltas Hass\",\"categoria\":\"Frutas Frescas\",\"precio\":2500,\"descuento\":0,\"stock\":5}");
        if (token != null) req.header("Authorization", "Bearer " + token);
        return mvc.perform(req);
    }

    @Test
    void loginDevuelveTokenRolYRefresh() throws Exception {
        JsonNode r = login("admin", "admin123");
        assertThat(r.get("rol").asText()).isEqualTo("ADMIN");
        assertThat(r.get("token").asText()).isNotBlank();
        assertThat(r.get("refreshToken").asText()).isNotBlank();
        assertThat(r.get("usuario").has("password")).isFalse();
    }

    @Test
    void loginRespondeIgualSiElUsuarioNoExisteOSiLaClaveEsIncorrecta() throws Exception {
        String noExiste = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"nadie\",\"password\":\"x1234567\"}"))
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        String claveMala = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"x1234567\"}"))
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        assertThat(noExiste).isEqualTo(claveMala);
    }

    @Test
    void elCatalogoEsPublico() throws Exception {
        mvc.perform(get("/api/productos")).andExpect(status().isOk());
        mvc.perform(get("/api/categorias")).andExpect(status().isOk());
    }

    @Test
    void soloAdminPuedeCrearProductos() throws Exception {
        crearProducto(null).andExpect(status().isUnauthorized());
        crearProducto(tokenCliente()).andExpect(status().isForbidden());
        crearProducto("token-falso").andExpect(status().isUnauthorized());
        crearProducto(tokenAdmin()).andExpect(status().isCreated()).andExpect(jsonPath("$.nombre").value("Paltas Hass"));
    }

    @Test
    void validaLosDatosDelProducto() throws Exception {
        mvc.perform(post("/api/productos").header("Authorization", "Bearer " + tokenAdmin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"\",\"precio\":-1,\"stock\":0,\"categoria\":\"X\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nombre").exists())
                .andExpect(jsonPath("$.campos.precio").exists());
    }

    @Test
    void refreshEntregaUnTokenNuevoYNoAceptaUnTokenDeAcceso() throws Exception {
        JsonNode r = login("admin", "admin123");
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + r.get("refreshToken").asText() + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty()).andExpect(jsonPath("$.rol").value("ADMIN"));
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + r.get("token").asText() + "\"}"))
                .andExpect(status().isUnauthorized());
        // El token de renovacion no sirve para llamar a la API.
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + r.get("refreshToken").asText()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registroCreaUnClienteYRechazaCorreoRepetido() throws Exception {
        String body = "{\"nombre\":\"Ana Soto\",\"correo\":\"ana.soto@gmail.com\",\"password\":\"Clave1234\",\"telefono\":\"912345678\",\"direccion\":\"Los Olmos 123\"}";
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.rol").value("USER")).andExpect(jsonPath("$.telefono").value("912345678"));
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
        assertThat(login("ana.soto@gmail.com", "Clave1234").get("rol").asText()).isEqualTo("USER");
    }

    @Test
    void elPedidoCalculaTotalesEnElServidorYDescuentaStock() throws Exception {
        Producto p = new Producto();
        p.setNombre("Tomates");
        p.setCategoria("Verduras Orgánicas");
        p.setPrecio(1000.0);
        p.setDescuento(10);
        p.setStock(5);
        p = productoRepository.save(p);

        String pedido = "{\"items\":[{\"productoId\":" + p.getId() + ",\"cantidad\":3}],\"nombre\":\"Ana\",\"apellidos\":\"Soto\","
                + "\"correo\":\"ana@gmail.com\",\"calle\":\"Los Olmos 123\",\"region\":\"Región de Valparaíso\",\"comuna\":\"Quilpué\"}";
        mvc.perform(post("/api/pedidos").header("Authorization", "Bearer " + tokenCliente())
                        .contentType(MediaType.APPLICATION_JSON).content(pedido))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal").value(2700))   // 3 x 900 (10 % de descuento)
                .andExpect(jsonPath("$.iva").value(513))          // 19 % de 2700
                .andExpect(jsonPath("$.despacho").value(2990))    // bajo $25.000
                .andExpect(jsonPath("$.total").value(6203))
                .andExpect(jsonPath("$.usuarioId").isNumber());
        assertThat(productoRepository.findById(p.getId()).orElseThrow().getStock()).isEqualTo(2);

        // Ya no alcanza el stock: no se guarda nada y el stock no cambia.
        mvc.perform(post("/api/pedidos").contentType(MediaType.APPLICATION_JSON).content(pedido))
                .andExpect(status().isConflict());
        assertThat(productoRepository.findById(p.getId()).orElseThrow().getStock()).isEqualTo(2);

        mvc.perform(get("/api/pedidos/mis-pedidos").header("Authorization", "Bearer " + tokenCliente()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].items[0].nombre").value("Tomates"));
    }

    @Test
    void soloAdminVeTodosLosPedidosYUsuarios() throws Exception {
        mvc.perform(get("/api/pedidos").header("Authorization", "Bearer " + tokenCliente())).andExpect(status().isForbidden());
        mvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + tokenCliente())).andExpect(status().isForbidden());
        mvc.perform(get("/api/pedidos").header("Authorization", "Bearer " + tokenAdmin())).andExpect(status().isOk());
        mvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + tokenAdmin())).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].password").doesNotExist());
        mvc.perform(get("/api/reportes/resumen").header("Authorization", "Bearer " + tokenAdmin())).andExpect(status().isOk());
    }

    @Test
    void swaggerEsPublico() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }
}
