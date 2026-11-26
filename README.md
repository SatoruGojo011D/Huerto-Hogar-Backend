# HuertoHogar — Backend

API REST de la tienda HuertoHogar: Spring Boot 3.3.5, Spring Security con JWT, JPA/Hibernate y MySQL 8.4 en Docker. La consume el frontend en React (`Huerto-Hogar-Frontend`).

## Requisitos

- Java 17 o superior
- Maven 3.9+
- Docker Desktop (para MySQL)

## Cómo ejecutarlo

```sh
docker compose up -d      # levanta MySQL en el puerto 3306 (base huertohogar)
mvn spring-boot:run       # API en http://localhost:8080
```

- Swagger UI: http://localhost:8080/swagger-ui.html
- Especificación OpenAPI: http://localhost:8080/v3/api-docs

Al arrancar por primera vez se cargan 9 productos, sus categorías y dos cuentas de prueba. Los datos se conservan entre reinicios; para empezar de cero: `docker compose down -v`.

| Usuario | Contraseña | Rol |
|---|---|---|
| `admin` | `admin123` | ADMIN |
| `cliente@gmail.com` | `cliente123` | USER |

## Pruebas

```sh
mvn test
```

Usan H2 en memoria (no necesitan Docker) y cubren: login y mensaje único ante credenciales inválidas, permisos por rol (401 sin token, 403 con rol insuficiente), renovación de token, registro, validaciones, y el cálculo de totales y el descuento de stock de un pedido.

## Seguridad

- Contraseñas cifradas con BCrypt.
- Sesión sin estado (STATELESS): cada petición se autentica con `Authorization: Bearer <token>`.
- **Token de acceso** (1 hora) con el rol dentro y **token de renovación** (7 días) para `POST /api/auth/refresh`. Al renovar, el rol se vuelve a leer de la base de datos.
- La clave de firma viene de `application.yml` (`jwt.secret`), así los tokens siguen siendo válidos después de reiniciar el servidor. En producción se define con la variable `JWT_SECRET`.
- El login responde lo mismo si el usuario no existe o si la contraseña es incorrecta.
- Errores en JSON con el mismo formato: `{"error": "mensaje"}` (las validaciones agregan `"campos"`).

## Endpoints

| Método y ruta | Acceso | Descripción |
|---|---|---|
| `POST /api/auth/login` | Público | Login con usuario o correo. Devuelve `token`, `refreshToken`, `rol` y `usuario`. |
| `POST /api/auth/registro` | Público | Registro de cliente (nombre, correo, contraseña, teléfono, dirección). |
| `POST /api/auth/refresh` | Público | Entrega un token nuevo a partir del `refreshToken`. |
| `GET /api/auth/me` | Con token | Usuario y rol del token. |
| `GET /api/productos`, `/{id}`, `/stock-critico` | Público | Catálogo. |
| `POST/PUT/DELETE /api/productos` | ADMIN | Administrar productos. |
| `GET /api/categorias` | Público | Categorías con su cantidad de productos. |
| `POST/PUT/DELETE /api/categorias` | ADMIN | Renombrar actualiza los productos; no se elimina una categoría con productos. |
| `POST /api/pedidos` | Público | Checkout. Si llega un token, el pedido queda asociado a la cuenta. |
| `GET /api/pedidos/seguimiento/{codigo}` | Público | Estado del pedido (sin datos personales). |
| `GET /api/pedidos/mis-pedidos` | Con token | Pedidos del usuario de la sesión. |
| `GET /api/pedidos`, `/{id}`, `PUT /{id}/estado` | ADMIN | Ver todos los pedidos y cambiar su estado. |
| `GET/PUT /api/usuarios/me` | Con token | Ver y editar el perfil propio. |
| `GET/POST/PUT/DELETE /api/usuarios`, `GET /{id}/pedidos` | ADMIN | Administrar usuarios y ver su historial. |
| `GET /api/reportes/resumen` | ADMIN | Ventas, pedidos por estado, más vendidos, stock crítico. |

## Reglas de negocio (en el servidor)

Están en `service/PedidoService.java` y `service/CatalogoService.java`:

- El precio de cada línea sale de la base de datos con el descuento del producto aplicado (no se confía en el precio del navegador).
- IVA 19 % sobre el neto; despacho de $2.990, gratis desde $25.000 de neto.
- El stock se valida y descuenta en la misma transacción, con bloqueo de fila: si un producto no alcanza, no se guarda nada y se responde 409.
- Cada pedido guarda una copia del nombre y precio de los productos, así la boleta no cambia si después se edita el producto.
- Stock crítico: 10 unidades o menos.

## Estructura

```
src/main/java/com/example/demo/
├── config/       Inicializadores de datos y configuración de Swagger
├── controller/   Endpoints REST (Auth, Producto, Categoria, Pedido, Usuario, Reporte)
├── dto/          Datos de entrada (con @Valid) y de salida de la API
├── exception/    ApiException y manejador global de errores
├── model/        Entidades JPA: Usuario, Rol, Producto, Categoria, Pedido, DetallePedido
├── repository/   Repositorios Spring Data JPA
├── security/     JWT (JwtService, JwtFilter), UserDetailsService y SecurityConfig
└── service/      Lógica de negocio
```

## Variables de entorno opcionales

| Variable | Valor por defecto |
|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/huertohogar?...` |
| `DB_USER` / `DB_PASSWORD` | `huerto` / `huerto123` |
| `JWT_SECRET` | clave de desarrollo en `application.yml` |
| `JWT_EXPIRATION_MS` | `3600000` (1 hora) |
| `JWT_REFRESH_EXPIRATION_MS` | `604800000` (7 días) |
| `CORS_ORIGINS` | `http://localhost:5173` |
