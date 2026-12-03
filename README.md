# HuertoHogar — Backend

API REST de la tienda HuertoHogar: Spring Boot 3.3.5, Spring Security con JWT, JPA/Hibernate y MySQL 8.4 en Docker. La consume el frontend en React (`Huerto-Hogar-Frontend`).

## Requisitos

- Java 17 o superior
- Maven 3.9+
- Docker Desktop (para MySQL)

## Cómo ejecutarlo (paso a paso)

El orden importa: **base de datos → backend → frontend**. El backend necesita MySQL en el puerto 3306 para arrancar, y el frontend envía las llamadas a `/api` hacia `http://localhost:8080`.

### 1. Base de datos (MySQL en Docker)

Primero abre **Docker Desktop** y espera a que diga *Engine running*. Luego, en la carpeta del backend:

```sh
docker compose up -d
docker ps        # el contenedor huertohogar-mysql debe aparecer como (healthy)
```

### 2. Backend (Spring Boot), en una terminal nueva

```sh
cd Huerto-Hogar-Backend
mvn spring-boot:run
```

- Está listo cuando aparece `Started DemoApplication`. Deja esta terminal abierta.
- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- Especificación OpenAPI: http://localhost:8080/v3/api-docs

### 3. Frontend (React + Vite), en otra terminal

```sh
cd Huerto-Hogar-Frontend
npm install      # solo la primera vez o si cambian las dependencias
npm run dev
```

Abre http://localhost:5173. Tiene que ser ese puerto, porque el backend solo acepta peticiones (CORS) desde `http://localhost:5173`.

Al arrancar por primera vez se cargan 9 productos, sus categorías y dos cuentas de prueba.

### Para apagar todo

1. `Ctrl+C` en las terminales del frontend y del backend.
2. `docker compose down` en la carpeta del backend. Los datos se conservan; para empezar de cero usa `docker compose down -v`.

### Si `mvn spring-boot:run` no arranca

| Lo que aparece en la consola | Causa | Solución |
|---|---|---|
| `Communications link failure`, `Connection refused` o `Unable to open JDBC Connection` | MySQL no está corriendo (Docker Desktop cerrado o falta `docker compose up -d`) | Abrir Docker Desktop, ejecutar `docker compose up -d` y esperar a que esté `(healthy)` |
| `failed to connect to the docker API` | Docker Desktop no está abierto | Abrirlo y esperar a *Engine running* |
| `"mvn" no se reconoce` | Maven no está en el PATH, o la terminal se abrió antes de agregarlo | Cerrar y abrir la terminal, o usar la ruta completa a `mvn` |
| `Port 8080 was already in use` | Ya hay otro backend corriendo | Cerrarlo, o buscar el proceso con `netstat -ano \| findstr :8080` y terminarlo con `taskkill /PID <pid> /F` |
| `Access denied for user 'huerto'` | El volumen de MySQL se creó con otra contraseña | `docker compose down -v` y luego `docker compose up -d` (borra los datos) |
| `No plugin found for prefix 'spring-boot'` | El comando no se ejecutó en la carpeta del backend | Entrar a la carpeta que tiene el `pom.xml` |

### Cuentas de prueba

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
- **Token de acceso** (24 horas) con el rol dentro y **token de renovación** (7 días) para `POST /api/auth/refresh`. Al renovar, el rol se vuelve a leer de la base de datos.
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
| `JWT_EXPIRATION_MS` | `86400000` (24 horas) |
| `JWT_REFRESH_EXPIRATION_MS` | `604800000` (7 días) |
| `CORS_ORIGINS` | `http://localhost:5173` |
