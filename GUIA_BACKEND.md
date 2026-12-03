# Guía del Backend de HuertoHogar

Esta guía explica qué hace el backend de HuertoHogar, cómo está organizado y para qué sirve cada archivo.

> **Comentarios en el código:** todos los archivos del backend (Java, `application.yml`, `pom.xml` y `docker-compose.yml`) tienen un comentario en cada línea que explica qué hace. Esta guía da la visión general; el detalle línea por línea está en el propio código.

---

## 1. ¿Qué es este backend?

Es una **API REST** hecha con **Spring Boot 3**. El frontend de React (HuertoHogar) la usa para todo lo que necesita guardarse en el servidor:

1. **Cuentas y sesión:** login con **token JWT** (con el **rol** `ADMIN` o `USER`), registro de clientes, renovación del token y perfil propio.
2. **Catálogo:** productos y categorías. Cualquiera puede verlos; solo el `ADMIN` los modifica.
3. **Pedidos:** el checkout calcula en el servidor los precios, el IVA y el despacho, y **descuenta el stock**. Incluye el seguimiento público por código.
4. **Panel de administración:** gestión de usuarios, cambio de estado de los pedidos y reporte de ventas.
5. **Persistencia en MySQL**, que corre dentro de un contenedor de **Docker**.

### Reglas de acceso

| Acción | ¿Necesita token? |
|---|---|
| Login, registro y renovar el token (`/api/auth/login`, `/registro`, `/refresh`) | No |
| Ver productos y categorías (`GET /api/productos...`, `GET /api/categorias`) | No |
| Comprar (`POST /api/pedidos`) | No; si se envía un token, el pedido queda asociado a esa cuenta |
| Seguimiento de un pedido (`GET /api/pedidos/seguimiento/{codigo}`) | No |
| Mi perfil, mis pedidos y `/api/auth/me` | Sí, de **cualquier rol** |
| Crear, editar o eliminar productos y categorías | Sí, rol **ADMIN** |
| Ver todos los pedidos, cambiar su estado y ver reportes | Sí, rol **ADMIN** |
| Administrar usuarios (`/api/usuarios/...`, salvo `/me`) | Sí, rol **ADMIN** |

Si **falta el token** o no es válido, la respuesta es **401**. Si el token es válido pero **el rol no alcanza**, es **403**.

---

## 2. Tecnologías

| Tecnología | Versión | Para qué se usa |
|---|---|---|
| Java | 17 | Lenguaje del proyecto |
| Spring Boot | 3.3.5 | Framework base: servidor web y configuración automática |
| Spring Web | (de Spring Boot) | Endpoints REST (`@RestController`) |
| Spring Data JPA + Hibernate | (de Spring Boot) | Guardar y leer objetos Java en la base de datos sin escribir SQL |
| Spring Validation | (de Spring Boot) | Validar los datos que llegan (`@NotBlank`, `@Email`, `@Min`...) |
| Spring Security 6 | (de Spring Boot) | Proteger los endpoints según el rol |
| JJWT | 0.12.6 | Crear y validar los tokens JWT (HS256) |
| BCrypt | (de Spring Security) | Encriptar las contraseñas |
| springdoc-openapi (Swagger UI) | 2.6.0 | Página web para ver y probar los endpoints |
| MySQL | 8.4 | Base de datos (en Docker) |
| H2 | (de Spring Boot) | Base de datos en memoria, **solo para las pruebas** |
| JUnit 5 + MockMvc | (de Spring Boot) | Pruebas automáticas de la API |
| Maven | 3.9 | Descargar dependencias, compilar, probar y ejecutar |

---

## 3. Estructura de carpetas

```
Huerto-Hogar-Backend/
├── pom.xml                          → Dependencias y configuración de Maven
├── docker-compose.yml               → Contenedor de MySQL
├── GUIA_BACKEND.md                  → Esta guía
├── README.md                        → Resumen rápido del proyecto
└── src/
    ├── main/
    │   ├── resources/application.yml   → Configuración: MySQL, JPA, JWT, CORS, Swagger
    │   └── java/com/example/demo/
    │       ├── DemoApplication.java     → Punto de entrada (main)
    │       ├── model/                   → Entidades (tablas)
    │       │   ├── Usuario.java, Rol.java
    │       │   ├── Producto.java, Categoria.java
    │       │   └── Pedido.java, DetallePedido.java
    │       ├── repository/              → Acceso a la base de datos
    │       │   ├── UsuarioRepository.java, ProductoRepository.java
    │       │   └── CategoriaRepository.java, PedidoRepository.java
    │       ├── dto/                     → Objetos que entran y salen como JSON (18 records)
    │       ├── service/                 → Reglas de negocio
    │       │   ├── CatalogoService.java
    │       │   ├── PedidoService.java
    │       │   └── UsuarioService.java
    │       ├── controller/              → Endpoints REST
    │       │   ├── AuthController.java, UsuarioController.java, AdminUsuarioController.java
    │       │   ├── ProductoController.java, CategoriaController.java
    │       │   └── PedidoController.java, ReporteController.java
    │       ├── security/                → JWT y reglas de acceso
    │       │   ├── JwtService.java, JwtFilter.java
    │       │   └── CustomUserDetailsService.java, SecurityConfig.java
    │       ├── exception/               → Manejo de errores en JSON
    │       │   ├── ApiException.java
    │       │   └── GlobalExceptionHandler.java
    │       └── config/                  → Datos iniciales y Swagger
    │           ├── ProductoInitializer.java, DataInitializer.java
    │           └── OpenApiConfig.java
    └── test/
        ├── resources/application.yml   → Configuración de pruebas (H2)
        └── java/com/example/demo/ApiIntegrationTest.java → 10 pruebas de la API
```

### Arquitectura en capas

```
  Frontend (React)
        │  petición HTTP (JSON) + "Authorization: Bearer <token>" (opcional)
        ▼
  ┌──────────────┐
  │  security/   │  ← JwtFilter lee el token; SecurityConfig decide si deja pasar (401 / 403)
  └──────┬───────┘
         ▼
  ┌──────────────┐
  │ controller/  │  ← recibe la petición, valida el DTO (@Valid) y llama al service
  └──────┬───────┘
         ▼
  ┌──────────────┐
  │  service/    │  ← reglas de negocio: precios, stock, permisos especiales, validaciones
  └──────┬───────┘
         ▼
  ┌──────────────┐
  │ repository/  │  ← lee o guarda en la base de datos
  └──────┬───────┘
         ▼
  ┌──────────────┐
  │   model/     │  ← las clases que representan las tablas
  └──────┬───────┘
         ▼
      MySQL (Docker)

  Si algo falla en cualquier capa → exception/GlobalExceptionHandler responde {"error": "..."}
```

---

## 4. Cómo ejecutarlo

**Requisitos:** Java 17 o superior, Maven y Docker Desktop.

1. Abrir **Docker Desktop** y esperar a que diga *Engine running*.
2. En la carpeta del backend, levantar MySQL:
   ```bash
   cd C:\Huerto-Hogar-ev3\Huerto-Hogar-Backend
   docker compose up -d
   ```
3. Ejecutar el backend (en la misma carpeta):
   ```bash
   mvn spring-boot:run
   ```
   Si la terminal dice `"mvn" no se reconoce`, se cierra y se vuelve a abrir, o se usa la ruta completa: `C:\Users\osmer\tools\apache-maven-3.9.9\bin\mvn spring-boot:run`.
4. Está listo cuando aparece `Started DemoApplication`. El backend queda en **http://localhost:8080**, y en la consola aparece:
   ```
   Cuentas de demostración disponibles: admin / admin123 (ADMIN) y cliente@gmail.com / cliente123 (USER)
   ```

**Cuentas de prueba:**

| Usuario | Contraseña | Rol | Qué puede hacer |
|---|---|---|---|
| `admin` | `admin123` | `ADMIN` | Todo el panel: productos, categorías, pedidos, usuarios y reportes |
| `cliente@gmail.com` | `cliente123` | `USER` | Comprar, ver sus pedidos y editar su perfil |

**Swagger:** http://localhost:8080/swagger-ui.html (ver la sección 11).

En el selector **Select a definition** (arriba a la derecha) se eligen las vistas por rol, definidas en `config/OpenApiConfig.java` con las mismas reglas de `SecurityConfig`:

| Vista | Qué muestra | Endpoints |
|---|---|---|
| **1. API completa** | Todos los endpoints | 30 |
| **2. Público (sin token)** | Login, registro, refresh, ver el catálogo, comprar y el seguimiento | 9 |
| **3. Cliente (rol USER)** | Lo público más lo de su cuenta: `/api/auth/me`, mi perfil, mis pedidos y el detalle de sus boletas | 14 |
| **4. Administrador (rol ADMIN)** | La autenticación más lo exclusivo del admin: crear, editar y eliminar productos y categorías, todos los pedidos y sus boletas, usuarios y reportes | 21 |

**Pruebas automáticas** (no necesitan Docker, usan H2):
```bash
mvn test
```
Resultado esperado: `Tests run: 10, Failures: 0, Errors: 0` y `BUILD SUCCESS`.

**Comandos útiles de Docker:**

| Comando | Qué hace |
|---|---|
| `docker compose up -d` | Levanta MySQL en segundo plano |
| `docker compose down` | Detiene MySQL **conservando** los datos |
| `docker compose down -v` | Detiene MySQL y **borra** todos los datos |
| `docker ps` | Muestra los contenedores en ejecución |

---

## 5. Archivos de configuración

### 5.1 `pom.xml`

Es el archivo de **Maven**: define el proyecto y sus **dependencias**.

| Dependencia | Para qué |
|---|---|
| `spring-boot-starter-parent` 3.3.5 | Hereda versiones compatibles de todas las librerías de Spring |
| `spring-boot-starter-web` | Servidor Tomcat y API REST con JSON |
| `spring-boot-starter-data-jpa` | JPA/Hibernate |
| `spring-boot-starter-security` | Spring Security |
| `spring-boot-starter-validation` | Validaciones de los DTO (`@Valid`) |
| `mysql-connector-j` | Driver de MySQL |
| `jjwt-api`, `jjwt-impl`, `jjwt-jackson` 0.12.6 | Librería JWT: la interfaz, la implementación y la conversión a JSON |
| `springdoc-openapi-starter-webmvc-ui` 2.6.0 | Swagger UI |
| `spring-boot-starter-test`, `spring-security-test`, `h2` | Solo para las pruebas |
| `spring-boot-maven-plugin` | Permite usar `mvn spring-boot:run` |

### 5.2 `src/main/resources/application.yml`

| Clave | Valor por defecto | Significado |
|---|---|---|
| `spring.datasource.url` | `jdbc:mysql://localhost:3306/huertohogar...` | Dónde está MySQL |
| `spring.datasource.username` / `password` | `huerto` / `huerto123` | Usuario de MySQL |
| `spring.jpa.hibernate.ddl-auto` | `update` | Crea o actualiza las tablas a partir de `model/`, **sin borrar datos** |
| `spring.jpa.open-in-view` | `false` | Cierra la conexión al terminar el service (buena práctica) |
| `jwt.secret` | Texto Base64 fijo | Clave con la que se **firman** los tokens. Es fija, así los tokens **siguen sirviendo después de reiniciar** |
| `jwt.expiration-ms` | `86400000` (24 horas) | Duración del token de acceso |
| `jwt.refresh-expiration-ms` | `604800000` (7 días) | Duración del token de renovación |
| `app.cors-origins` | `http://localhost:5173` | Desde qué páginas el navegador puede llamar a la API |
| `springdoc.swagger-ui.path` | `/swagger-ui.html` | URL de Swagger |

La sintaxis `${DB_URL:valor}` significa: "usa la variable de entorno `DB_URL` si existe; si no, usa este valor". Así se cambia la configuración (por ejemplo, en producción) **sin tocar el código**. Las variables disponibles son `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `JWT_EXPIRATION_MS`, `JWT_REFRESH_EXPIRATION_MS` y `CORS_ORIGINS`.

> El IDE puede marcar `jwt` y `app` como *Unknown property*. Es normal: son propiedades propias del proyecto, no de Spring.

### 5.3 `src/test/resources/application.yml`

Reemplaza la configuración durante `mvn test`. Usa **H2 en memoria** (`MODE=MySQL`) con `ddl-auto: create-drop`: las tablas se crean al empezar y se borran al terminar. Por eso las pruebas **no necesitan Docker**.

### 5.4 `docker-compose.yml`

Levanta **MySQL 8.4** en el contenedor `huertohogar-mysql`:

| Configuración | Valor | Significado |
|---|---|---|
| `MYSQL_DATABASE` | `huertohogar` | Base de datos que se crea al iniciar |
| `MYSQL_USER` / `MYSQL_PASSWORD` | `huerto` / `huerto123` | Usuario que usa el backend |
| `MYSQL_ROOT_PASSWORD` | `root` | Contraseña del superusuario |
| `ports: "3306:3306"` | — | MySQL accesible en `localhost:3306` |
| `volumes: mysql_data` | — | Los datos se guardan fuera del contenedor y no se pierden al detenerlo |
| `healthcheck` | `mysqladmin ping` cada 5 s | Docker revisa que MySQL esté respondiendo |
| `restart: unless-stopped` | — | Si Docker se reinicia, MySQL vuelve a levantarse solo |

Para ver las tablas con un cliente gráfico (MySQL Workbench, DBeaver, IntelliJ): host `localhost`, puerto `3306`, usuario `huerto`, contraseña `huerto123`, base `huertohogar`.

---

## 6. Código Java, archivo por archivo

### 6.1 `DemoApplication.java` — Punto de entrada

```java
@SpringBootApplication
public class DemoApplication {
    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }
}
```

**`@SpringBootApplication`** activa la configuración automática y hace que Spring **busque todas las clases** marcadas con `@Component`, `@Service`, `@RestController`, `@Configuration`, etc. y las cree solo. A esos objetos se les llama **beans**, y Spring los entrega a quien los pida en su constructor: eso es la **inyección de dependencias**.

---

### 6.2 Carpeta `model/` — Entidades

Una **entidad** (`@Entity`) es una clase Java que representa una **tabla**; cada objeto es una **fila**. Hibernate crea las tablas automáticamente (`ddl-auto: update`).

**Diagrama entidad-relación** (las 5 tablas de MySQL). Las líneas continuas son claves foráneas en MySQL; las punteadas son relaciones que mantiene el backend:

```mermaid
erDiagram
    USUARIO ||--o{ PEDIDO : "realiza (usuario_id)"
    PEDIDO ||--|{ DETALLE_PEDIDO : "contiene (pedido_id)"
    CATEGORIA ||..o{ PRODUCTO : "agrupa (por nombre)"
    PRODUCTO ||..o{ DETALLE_PEDIDO : "se vende en (producto_id)"

    USUARIO {
        bigint id PK
        varchar username UK
        varchar password
        enum rol
        varchar nombre
        varchar correo UK
        varchar telefono
        varchar direccion
        datetime fecha_registro
    }
    CATEGORIA {
        bigint id PK
        varchar nombre UK
        varchar descripcion
    }
    PRODUCTO {
        bigint id PK
        varchar nombre
        varchar categoria
        double precio
        int descuento
        int stock
        varchar unidad
        varchar origen
        varchar descripcion
        varchar practicas
        varchar impacto
        varchar imagen_url
    }
    PEDIDO {
        bigint id PK
        varchar codigo UK
        datetime fecha
        varchar fecha_entrega
        int estado
        bigint usuario_id FK
        varchar cliente_nombre
        varchar cliente_correo
        varchar calle
        varchar departamento
        varchar region
        varchar comuna
        varchar indicaciones
        bigint subtotal
        bigint iva
        bigint despacho
        bigint total
    }
    DETALLE_PEDIDO {
        bigint id PK
        bigint pedido_id FK
        bigint producto_id
        varchar nombre
        varchar imagen_url
        bigint precio_original
        bigint precio_unitario
        int cantidad
        bigint subtotal
    }
```

#### `Usuario.java` — tabla `usuario`

| Campo | Tipo | Detalle |
|---|---|---|
| `id` | `Long` | Clave primaria autoincremental |
| `username` | `String` | Único y obligatorio. Para los clientes es su correo |
| `password` | `String` | Hash **BCrypt** (60 caracteres; la columna admite 100) |
| `rol` | `Rol` | `ADMIN` o `USER`, guardado como texto (`@Enumerated(EnumType.STRING)`). Por defecto `USER` |
| `nombre`, `telefono`, `direccion` | `String` | Datos del perfil |
| `correo` | `String` | Único. También sirve para iniciar sesión |
| `fechaRegistro` | `LocalDateTime` | Se llena sola con `@PrePersist` al crear la cuenta |

#### `Rol.java`

Un **enum** con los roles `ADMIN` y `USER`. Al ser una lista cerrada, es imposible guardar un rol mal escrito.

#### `Producto.java` — tabla `producto`

| Campo | Ejemplo | Detalle |
|---|---|---|
| `id` | `1` | Clave primaria |
| `nombre` | `Manzanas Fuji` | Obligatorio |
| `descripcion` | `Manzanas crocantes...` | Hasta 500 caracteres |
| `categoria` | `Frutas Frescas` | Nombre de la categoría (texto) |
| `precio` | `1200.0` | Obligatorio, en pesos |
| `descuento` | `10` | Porcentaje (0 a 90) |
| `stock` | `32` | Baja con cada compra |
| `unidad`, `origen` | `kg`, `Valle del Maule` | Datos para la ficha |
| `practicas`, `impacto` | — | Textos de sostenibilidad (hasta 500) |
| `imagenUrl` | `img/manzanas-fuji.png` | Ruta de la imagen **en el frontend** |

#### `Categoria.java` — tabla `categoria`

`id`, `nombre` (único, hasta 60 caracteres) y `descripcion`. El producto guarda el **nombre** de su categoría; por eso, al renombrar una categoría, `CatalogoService` actualiza también sus productos.

#### `Pedido.java` — tabla `pedido`

La boleta de una compra.

| Campo | Detalle |
|---|---|
| `codigo` | Código público único, por ejemplo `HH-48213` |
| `fecha`, `fechaEntrega` | Fecha de compra y de entrega elegida |
| `estado` | 1 Confirmado, 2 En preparación, 3 En camino, 4 Entregado |
| `usuario` | `@ManyToOne` hacia `Usuario`. Es `null` en las compras sin cuenta |
| `clienteNombre`, `clienteCorreo`, `calle`, `departamento`, `region`, `comuna`, `indicaciones` | Datos del checkout |
| `subtotal`, `iva`, `despacho`, `total` | Montos en pesos, calculados por el servidor |
| `detalles` | `@OneToMany` con las líneas. `cascade = ALL` guarda y borra las líneas junto con el pedido |

#### `DetallePedido.java` — tabla `detalle_pedido`

Una línea del pedido. Guarda una **copia** del nombre, la imagen y los precios del producto **al momento de la compra** (`precioOriginal`, `precioUnitario` con descuento, `cantidad`, `subtotal`). Así la boleta no cambia si después se edita o elimina el producto.

---

### 6.3 Carpeta `repository/` — Acceso a datos

Un repositorio es una **interfaz** que extiende `JpaRepository<Entidad, TipoDelId>`. **Spring escribe la implementación automáticamente.** De regalo trae `findAll()`, `findById()`, `save()`, `delete()`, `count()`, `existsById()`, etc. Además, Spring **deduce la consulta a partir del nombre del método**:

| Repositorio | Método | Consulta que genera |
|---|---|---|
| `UsuarioRepository` | `findByUsername`, `findByCorreoIgnoreCase`, `existsByCorreoIgnoreCase`... | Buscar o verificar por usuario o correo |
| | `buscarPorUsuarioOCorreo(login)` | Método `default` propio: busca por usuario y, si no lo encuentra, por correo (lo usa el login) |
| `ProductoRepository` | `findByCategoriaIgnoreCase` | Productos de una categoría |
| | `countByCategoriaIgnoreCase` | Cuántos productos tiene una categoría |
| | `findByStockLessThanEqualOrderByStockAsc(10)` | Productos con stock crítico |
| | `findByIdParaActualizar(id)` | `@Lock(PESSIMISTIC_WRITE)`: **bloquea la fila** mientras se descuenta el stock, para que dos compras simultáneas no vendan la misma unidad |
| | `renombrarCategoria(anterior, nuevo)` | `@Modifying @Query`: `UPDATE` masivo de la categoría de los productos |
| `CategoriaRepository` | `findAllByOrderByNombreAsc`, `findByNombreIgnoreCase`, `existsByNombreIgnoreCase` | Listar y buscar categorías |
| `PedidoRepository` | `findAllByOrderByFechaDesc`, `findByUsuarioIdOrderByFechaDesc`, `findByCodigo`, `existsByCodigo` | Listar y buscar pedidos |
| | `desvincularUsuario(id)` | Deja `usuario = null` en los pedidos de una cuenta que se va a eliminar |

---

### 6.4 Carpeta `dto/` — Datos que entran y salen

Un **DTO** (*Data Transfer Object*) es la forma del JSON que recibe o devuelve un endpoint. Todos son **`record`**: clases inmutables a las que Java les genera solo el constructor, los getters, `equals` y `toString`.

Sirven para dos cosas:
1. **Validar** lo que llega, con anotaciones (`@NotBlank`, `@Email`, `@Size`, `@Min`, `@Max`, `@Pattern`). Si el controlador recibe `@Valid @RequestBody`, Spring revisa las reglas antes de entrar al método.
2. **No exponer datos internos.** Por ejemplo, `UsuarioResponse` **nunca** incluye la contraseña.

| Entrada (Request) | Uso |
|---|---|
| `LoginRequest` | `username` (usuario o correo) y `password` |
| `RegistroRequest` | Registro de un cliente. La contraseña debe tener de 8 a 72 caracteres, con letras y números |
| `RefreshRequest` | `refreshToken` |
| `PerfilRequest` | Editar el perfil propio (para cambiar la contraseña exige `passwordActual`) |
| `UsuarioAdminRequest` | Crear o editar un usuario desde el panel, con su `rol` |
| `ProductoRequest` | Crear o editar un producto (precio ≥ 0, descuento de 0 a 90, stock ≥ 0) |
| `CategoriaRequest` | Crear o renombrar una categoría |
| `PedidoRequest` + `ItemPedidoRequest` | Checkout: lista de `{productoId, cantidad}` (de 1 a 100) y los datos de despacho. **No trae precios:** los pone el servidor |
| `EstadoPedidoRequest` | Nuevo estado (de 1 a 4) |

| Salida (Response) | Uso |
|---|---|
| `AuthResponse` | `token`, `refreshToken`, `tipo` ("Bearer"), `expiraEnSegundos`, `username`, `rol` y `usuario` |
| `UsuarioResponse` | Perfil sin contraseña. `UsuarioResponse.de(usuario)` convierte la entidad |
| `CategoriaResponse` | Categoría más `cantidadProductos` |
| `PedidoResponse` + `DetallePedidoResponse` | Pedido completo con sus líneas y montos |
| `SeguimientoResponse` | Solo el código, el estado y las fechas: **sin datos personales** (es público) |
| `ReporteResponse` | Ventas totales, cantidad de pedidos, ticket promedio, unidades vendidas, usuarios, productos, stock crítico, pedidos por estado y ranking de más vendidos |

---

### 6.5 Carpeta `service/` — Reglas de negocio

Ver la explicación detallada en la **sección 11, primera pregunta**. Resumen:

| Service | Responsabilidad |
|---|---|
| `CatalogoService` | CRUD de productos y categorías; crea la categoría si no existe; impide categorías repetidas y borrar una categoría con productos; renombra en cascada |
| `PedidoService` | Checkout (precio con descuento, IVA 19 %, despacho de $2.990 o gratis desde $25.000 netos, descuento de stock con bloqueo), seguimiento, cambio de estado y reportes |
| `UsuarioService` | Registro (siempre rol `USER`), perfil propio, CRUD de usuarios para el admin, correo único, reglas de contraseña y protecciones (el admin no puede borrarse ni cambiarse el rol a sí mismo) |

Sus métodos llevan **`@Transactional`**: si algo falla a mitad de camino (por ejemplo, falta stock del segundo producto), **se deshacen todos los cambios**. Los métodos que solo leen usan `@Transactional(readOnly = true)`.

---

### 6.6 Carpeta `security/` — Seguridad y JWT

```
1. LOGIN
   Frontend ──POST /api/auth/login {username, password}──▶ AuthController
                                                              │ AuthenticationManager compara la clave con BCrypt
                                                              │ JwtService crea 2 tokens: access (con rol) y refresh
   Frontend ◀── {token, refreshToken, rol: "ADMIN", usuario} ──┘

2. PETICIÓN PROTEGIDA (ej: crear producto)
   Frontend ──POST /api/productos + "Authorization: Bearer <token>"──▶ JwtFilter
                                                              │ valida firma y vencimiento
                                                              │ exige tipo "access" y lee el rol
                                                              │ marca la petición como autenticada (ROLE_ADMIN)
                                                              ▼
                                                        SecurityConfig:
                                                          sin token / inválido → 401
                                                          rol USER             → 403
                                                          rol ADMIN            → pasa
                                                              ▼
                                                        ProductoController → CatalogoService

3. RENOVACIÓN (cuando el token de acceso vence, a las 24 horas)
   Frontend ──POST /api/auth/refresh {refreshToken}──▶ AuthController
                                                        │ valida que sea de tipo "refresh"
                                                        │ vuelve a leer el rol desde MySQL
   Frontend ◀── tokens nuevos ──────────────────────────┘
```

#### ¿Qué es un JWT?

Un **JSON Web Token** es un texto con tres partes separadas por puntos: `encabezado.contenido.firma`.

- El **contenido** guarda el usuario (`sub`), el tipo (`tipo`), el rol (`rol`, solo en el token de acceso), la fecha de emisión (`iat`) y la de vencimiento (`exp`):
  ```json
  { "sub": "cliente@gmail.com", "tipo": "access", "iat": 1795524554, "exp": 1795528154, "rol": "USER" }
  ```
- La **firma** se calcula con `jwt.secret`, que solo conoce el servidor. Si alguien modifica el token (por ejemplo, para cambiar `USER` por `ADMIN`), la firma deja de coincidir y se rechaza.
- El servidor **no guarda sesiones** (*stateless*): todo lo que necesita viene en el token.

#### Dos tipos de token

| | Token de acceso (`access`) | Token de renovación (`refresh`) |
|---|---|---|
| Duración | 24 horas | 7 días |
| Lleva el rol | Sí | No |
| Para qué sirve | Se envía en cada petición (`Authorization: Bearer ...`) | Solo para `POST /api/auth/refresh` |
| Si se usa en el lugar equivocado | `/refresh` lo rechaza con 401 | `JwtFilter` lo ignora y la ruta protegida responde 401 |

#### `JwtService.java`

- El constructor lee `jwt.secret`, `jwt.expiration-ms` y `jwt.refresh-expiration-ms` con `@Value` y convierte la clave Base64 en una `SecretKey` HMAC.
- `generateToken(username, rol)`: crea el token de acceso.
- `generateRefreshToken(username)`: crea el token de renovación.
- `parse(token)`: verifica la firma y el vencimiento, y devuelve los *claims*. Si el token no es válido, lanza `JwtException`.
- `esDeTipo(claims, tipo)`: comprueba si el token es `access` o `refresh`.
- `construir(...)` (privado): arma cualquiera de los dos tokens.

#### `JwtFilter.java`

Extiende `OncePerRequestFilter`: se ejecuta **una vez por cada petición**, antes del controlador.
1. Lee el header `Authorization`. Si no empieza con `Bearer `, deja pasar la petición **sin autenticar**.
2. Valida el token con `jwtService.parse(...)`.
3. Si es de tipo `access` y trae usuario y rol, guarda en el `SecurityContextHolder` un usuario autenticado con la autoridad `ROLE_<rol>`.
4. Si el token está vencido, mal formado o mal firmado, **lo ignora** (no lanza error). La petición sigue sin autenticar, y si la ruta lo exige, `SecurityConfig` responde **401**.

#### `CustomUserDetailsService.java`

Implementa `UserDetailsService`: le dice a Spring Security cómo **buscar un usuario** durante el login. Acepta el usuario (`admin`) o el correo (`cliente@gmail.com`), y entrega el rol con el prefijo `ROLE_`, que es el que espera `hasRole("ADMIN")`.

#### `SecurityConfig.java`

| Bean / configuración | Qué hace |
|---|---|
| `passwordEncoder()` | `BCryptPasswordEncoder`: encripta las contraseñas con "sal" aleatoria; para comparar se usa `matches()` |
| `authenticationManager()` | Crea a mano un `ProviderManager` con un `DaoAuthenticationProvider` (usuarios de MySQL + BCrypt). Si el usuario no existe, responde igual que con una contraseña mala |
| `.cors(...)` | Permite que el navegador llame a la API desde `app.cors-origins`, con `GET, POST, PUT, PATCH, DELETE, OPTIONS` |
| `.csrf(disable)` | CSRF solo protege sesiones con cookies; con JWT no hace falta |
| `.authorizeHttpRequests(...)` | Las reglas de la tabla de la sección 1, evaluadas **de arriba hacia abajo** |
| `.exceptionHandling(...)` | Sin autenticación → **401** `{"error":"Debes iniciar sesión o tu sesión expiró."}`. Rol insuficiente → **403** `{"error":"No tienes permisos para realizar esta acción."}` |
| `.sessionManagement(STATELESS)` | No crea sesiones en el servidor |
| `.addFilterBefore(jwtFilter, ...)` | Ejecuta `JwtFilter` antes del filtro de login de Spring |

---

### 6.7 Carpeta `controller/` — Endpoints REST

Anotaciones comunes:
- `@RestController` + `@RequestMapping("/api/...")`: la clase responde JSON bajo esa ruta.
- `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping`: el método HTTP de cada endpoint.
- `@PathVariable`: toma un valor de la URL (`/{id}`). `@RequestParam`: toma un parámetro (`?categoria=`). `@RequestBody`: convierte el JSON en el DTO.
- `@ResponseStatus(CREATED)` → **201**; `@ResponseStatus(NO_CONTENT)` → **204**.
- `Authentication authentication`: Spring entrega el usuario que dejó `JwtFilter`; `authentication.getName()` es el `username`.
- `@Tag`, `@Operation` y `@SecurityRequirement(name = "bearerAuth")`: documentación y candado en Swagger.

Los controladores son **delgados**: reciben, validan y llaman al service. Las reglas están en `service/`.

#### `AuthController` — `/api/auth`

| Método | Ruta | Token | Qué hace | Respuesta |
|---|---|---|---|---|
| POST | `/login` | No | Inicia sesión con el usuario o el correo | 200 `AuthResponse` / 401 |
| POST | `/registro` | No | Crea un cliente (rol `USER`) | 201 `UsuarioResponse` / 409 si el correo existe |
| POST | `/refresh` | No (manda el `refreshToken` en el cuerpo) | Entrega tokens nuevos | 200 / 401 |
| GET | `/me` | Cualquier rol | Datos del dueño del token | 200 `UsuarioResponse` |

#### `ProductoController` — `/api/productos`

| Método | Ruta | Token | Respuesta |
|---|---|---|---|
| GET | `/` (opcional `?categoria=`) | No | 200 lista |
| GET | `/stock-critico` | No | 200 productos con stock ≤ 10 |
| GET | `/{id}` | No | 200 / 404 |
| POST | `/` | ADMIN | **201** producto creado |
| PUT | `/{id}` | ADMIN | 200 / 404 |
| DELETE | `/{id}` | ADMIN | **204** / 404 |

#### `CategoriaController` — `/api/categorias`

| Método | Ruta | Token | Respuesta |
|---|---|---|---|
| GET | `/` | No | 200 lista con `cantidadProductos` |
| POST | `/` | ADMIN | 201 / 409 si el nombre existe |
| PUT | `/{id}` | ADMIN | 200 (renombra también los productos) / 409 |
| DELETE | `/{id}` | ADMIN | 204 / **409 si tiene productos** |

#### `PedidoController` — `/api/pedidos`

| Método | Ruta | Token | Respuesta |
|---|---|---|---|
| POST | `/` | Opcional | 201 `PedidoResponse` / 409 si falta stock / 404 si un producto no existe |
| GET | `/seguimiento/{codigo}` | No | 200 `SeguimientoResponse` / 404 |
| GET | `/mis-pedidos` | Cualquier rol | 200 pedidos del usuario |
| GET | `/boleta/{codigo}` | Cualquier rol | 200 boleta completa (cliente, dirección, productos y montos). El cliente solo ve las suyas; una boleta ajena da 404. El admin ve cualquiera |
| GET | `/` | ADMIN | 200 todos los pedidos |
| GET | `/{id}` | ADMIN | 200 / 404 |
| PUT | `/{id}/estado` | ADMIN | 200 (cuerpo `{"estado": 1..4}`) |

#### `UsuarioController` — `/api/usuarios/me` (grupo "Usuarios" en Swagger)

La cuenta propia del usuario que inició sesión, de cualquier rol.

| Método | Ruta | Token | Respuesta |
|---|---|---|---|
| GET | `/me` | Cualquier rol | 200 mi perfil |
| PUT | `/me` | Cualquier rol | 200 / 400 si la contraseña actual no coincide |

#### `AdminUsuarioController` — `/api/usuarios` (grupo "Administración de usuarios" en Swagger)

La gestión de cuentas y roles desde el panel, solo para ADMIN. Usa las mismas rutas `/api/usuarios`; se separó en su propio controlador para que en Swagger no se mezcle con la cuenta propia.

| Método | Ruta | Token | Respuesta |
|---|---|---|---|
| GET | `/` | ADMIN | 200 lista (sin contraseñas) |
| GET | `/{id}` | ADMIN | 200 / 404 |
| GET | `/{id}/pedidos` | ADMIN | 200 historial de compras |
| POST | `/` | ADMIN | 201 / 409 |
| PUT | `/{id}` | ADMIN | 200 / 409 si intenta cambiar su propio rol |
| DELETE | `/{id}` | ADMIN | 204 / 409 si intenta borrarse a sí mismo. Sus pedidos se conservan sin cuenta |

#### `ReporteController` — `/api/reportes`

| Método | Ruta | Token | Respuesta |
|---|---|---|---|
| GET | `/resumen` | ADMIN | 200 `ReporteResponse` (lo usa el dashboard del panel) |

---

### 6.8 Carpeta `exception/` — Errores en JSON

**`ApiException`** es un error de negocio que lleva su código HTTP. Tiene atajos: `ApiException.noEncontrado(...)` (404), `.conflicto(...)` (409) y `.datosInvalidos(...)` (400). Los services la lanzan, por ejemplo: `throw ApiException.conflicto("Este correo ya se encuentra registrado.")`.

**`GlobalExceptionHandler`** (`@RestControllerAdvice`) atrapa los errores de **todos** los controladores y responde siempre con el mismo formato:

```json
{ "error": "mensaje para el usuario" }
```

| Error | Código | Detalle |
|---|---|---|
| `ApiException` | El de la excepción | Usa su mensaje |
| Validación `@Valid` fallida | 400 | Agrega `"campos": {"nombre": "...", "precio": "..."}` |
| JSON mal formado o tipo incorrecto en la URL | 400 | "El formato de los datos enviados no es válido." |
| Restricción de la base (valor único repetido) | 409 | |
| Método HTTP no permitido | 405 | |
| Ruta inexistente | 404 | |
| Cualquier otro | 500 | Se registra en la consola; al cliente no se le muestran detalles internos |

---

### 6.9 Carpeta `config/` — Datos iniciales y Swagger

Los dos inicializadores implementan **`CommandLineRunner`**: su `run()` se ejecuta **una vez, justo después de arrancar**. `@Order` define en qué orden.

- **`ProductoInitializer`** (`@Order(1)`): si la tabla `producto` está **vacía**, carga los **9 productos** de la tienda (Manzanas Fuji, Naranjas Valencia, Plátanos Cavendish, Zanahorias Orgánicas, Espinacas Frescas, Pimientos Tricolores, Miel Orgánica, Quinua Orgánica y Leche Entera). Luego crea en la tabla `categoria` toda categoría usada por un producto que todavía no exista.
- **`DataInitializer`** (`@Order(2)`): crea `admin` / `admin123` (ADMIN) y `cliente@gmail.com` / `cliente123` (USER) **solo si no existen**, y completa los datos de perfil que les falten. **No borra nada**: los usuarios registrados desde la tienda se conservan.
- **`OpenApiConfig`**: solo lleva anotaciones. `@OpenAPIDefinition` define el título, la versión y las instrucciones que aparecen arriba en Swagger; `@SecurityScheme(name = "bearerAuth", ...)` hace aparecer el botón **Authorize**.

---

### 6.10 Pruebas — `ApiIntegrationTest.java`

`@SpringBootTest` arranca el backend completo (con H2) y `MockMvc` simula peticiones HTTP sin abrir un puerto. Hay 10 pruebas:

| Prueba | Qué comprueba |
|---|---|
| `loginDevuelveTokenRolYRefresh` | El login entrega token, refreshToken y rol, y nunca la contraseña |
| `loginRespondeIgualSiElUsuarioNoExisteOSiLaClaveEsIncorrecta` | No se puede adivinar qué usuarios existen |
| `elCatalogoEsPublico` | Productos y categorías se leen sin token |
| `soloAdminPuedeCrearProductos` | Sin token → 401, USER → 403, token falso → 401, ADMIN → 201 |
| `validaLosDatosDelProducto` | 400 con el detalle por campo |
| `refreshEntregaUnTokenNuevoYNoAceptaUnTokenDeAcceso` | Cada token solo sirve para lo suyo |
| `registroCreaUnClienteYRechazaCorreoRepetido` | Registro con rol USER; 409 si el correo se repite |
| `elPedidoCalculaTotalesEnElServidorYDescuentaStock` | 3 × $900 = $2.700 + IVA $513 + despacho $2.990 = $6.203; el stock baja de 5 a 2; sin stock suficiente responde 409 y no cambia nada |
| `soloAdminVeTodosLosPedidosYUsuarios` | Permisos del panel |
| `swaggerEsPublico` | `/v3/api-docs` responde sin token |

---

## 7. Ejemplos de uso (con curl)

**Ver productos (público):**
```bash
curl http://localhost:8080/api/productos
```

**Iniciar sesión:**
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

**Crear un producto (con el token del login):**
```bash
curl -X POST http://localhost:8080/api/productos \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer AQUI_VA_EL_TOKEN" \
  -d '{"nombre":"Tomates","categoria":"Verduras Organicas","precio":1300,"descuento":0,"stock":20,"unidad":"kg","imagenUrl":"img/pimentones.jpg"}'
```

**Comprar sin cuenta:**
```bash
curl -X POST http://localhost:8080/api/pedidos \
  -H "Content-Type: application/json" \
  -d '{"items":[{"productoId":1,"cantidad":2}],"nombre":"Ana","apellidos":"Soto","correo":"ana@gmail.com","calle":"Los Olmos 123","region":"Valparaiso","comuna":"Quilpue"}'
```

**Seguimiento de un pedido:**
```bash
curl http://localhost:8080/api/pedidos/seguimiento/HH-48213
```

**Renovar el token:**
```bash
curl -X POST http://localhost:8080/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"AQUI_VA_EL_REFRESH_TOKEN"}'
```

> En la terminal de Windows, las tildes en `-d '...'` pueden llegar mal codificadas y provocar un 400. Para probar con tildes conviene usar Swagger.

---

## 8. Cómo se conecta con el frontend

- En desarrollo, Vite (puerto **5173**) **reenvía** todas las rutas `/api` al backend en el **8080** (`vite.config.js` del frontend). Por eso el navegador no necesita CORS en desarrollo, aunque el backend también lo permite.
- `src/js/api.js` del frontend hace todas las llamadas:
  - Al iniciar sesión guarda en `localStorage` el `token`, el `refreshToken` y los datos del usuario, así la sesión se mantiene al recargar la página.
  - Las lecturas públicas van sin token; las protegidas envían `Authorization: Bearer <token>`.
  - Si una petición con token responde **401**, llama a `/api/auth/refresh`, obtiene un token nuevo y **repite la petición una vez**. Si la renovación también falla, cierra la sesión y lleva a `/cuenta?sesion=expirada`.
- Según el **rol** del login: `ADMIN` va al panel (`/admin`) y `USER` entra a la tienda (`/`).
- Productos, categorías, pedidos, usuarios, perfil y reportes salen del backend.

---

## 9. Errores comunes

| Síntoma | Causa probable | Solución |
|---|---|---|
| `"mvn" no se reconoce...` | La terminal se abrió antes de instalar Maven | Abrir una terminal nueva o usar la ruta completa de `mvn` |
| `No plugin found for prefix 'spring-boot'` | `mvn` se ejecutó en la carpeta del frontend | Hacer `cd` a `Huerto-Hogar-Backend` |
| `Communications link failure` al arrancar | MySQL no está corriendo | Abrir Docker Desktop y ejecutar `docker compose up -d` |
| `Port 8080 was already in use` | Ya hay otro backend corriendo | Detener el otro proceso |
| Login responde 401 | Usuario o contraseña incorrectos | Usar `admin` / `admin123` o `cliente@gmail.com` / `cliente123` |
| Endpoint protegido responde 401 | Falta el token, no empieza con `Bearer `, venció (24 h) o es un refreshToken | Volver a iniciar sesión o usar `/api/auth/refresh` |
| Endpoint protegido responde 403 | El token es de rol `USER` y la ruta exige `ADMIN` | Usar un token de `admin` |
| 400 con `"campos"` | Los datos no cumplen las validaciones | Leer el mensaje de cada campo |
| 409 al comprar | No hay stock suficiente | Revisar el stock del producto |
| 409 al borrar una categoría | Tiene productos asociados | Mover o borrar esos productos primero |
| El navegador muestra un error de CORS | El frontend no corre en `localhost:5173` | Agregar su dirección en `CORS_ORIGINS` / `app.cors-origins` |
| El IDE marca errores que `mvn compile` no muestra | Caché del servidor de lenguaje Java | VS Code: *Java: Clean Java Language Server Workspace* |

---

## 10. Limitaciones actuales

- **`jwt.secret` está escrito en `application.yml`.** Sirve para desarrollo; en producción debe definirse con la variable de entorno `JWT_SECRET`.
- **No se puede invalidar un token antes de que venza** (no hay lista negra): cerrar sesión solo borra el token en el navegador.
- **El carrito y las reseñas** siguen guardándose en el navegador (`localStorage` del frontend), no en el backend.
- **No hay pago real**: el checkout registra el pedido y descuenta el stock, pero no cobra.
- **Las imágenes** de los productos son rutas a archivos del frontend; el backend no sube archivos.
- `ddl-auto: update` es cómodo en desarrollo, pero en producción se usaría una herramienta de migraciones (Flyway o Liquibase).

---

## 11. Preguntas y respuestas

### Pregunta: En el backend, ¿qué son los services? Explica uno de ellos.

**Respuesta:**

**¿Qué es un service?**

Un *service* (servicio) es una clase que contiene la **lógica de negocio**: las reglas de la tienda. No recibe peticiones HTTP (eso lo hace el **controller**) ni habla directamente con SQL (eso lo hace el **repository**): está **en medio** y decide *qué* se puede hacer y *cómo*. Se marca con **`@Service`**.

Con `@Service`, Spring crea **un solo objeto** de la clase al arrancar y lo **inyecta** en quien lo pida en su constructor (**inyección de dependencias**):

```java
public ProductoController(CatalogoService catalogo) {
    this.catalogo = catalogo;   // Spring entrega el CatalogoService ya creado
}
```

**¿Por qué separar el service del controller?**

- El controlador queda **delgado**: recibe, valida y delega. Cualquier endpoint, inicializador o prueba puede reutilizar la misma regla.
- Las reglas quedan en **un solo lugar**. Por ejemplo, "el precio lo calcula el servidor" vive solo en `PedidoService`.
- Con **`@Transactional`**, todo lo que hace un método del service se guarda **junto o no se guarda**.

**Los services de este backend**

| Service | Qué hace | Quién lo usa |
|---|---|---|
| `CatalogoService` | Productos y categorías | `ProductoController`, `CategoriaController`, `ProductoInitializer` |
| `PedidoService` | Checkout, seguimiento, estados y reportes | `PedidoController`, `ReporteController`, `AdminUsuarioController` (historial) |
| `UsuarioService` | Registro, perfil y administración de usuarios | `AuthController`, `UsuarioController`, `AdminUsuarioController` |

Además, en `security/` hay dos clases marcadas con `@Service` que no son de negocio, sino de seguridad: `JwtService` (tokens) y `CustomUserDetailsService` (busca usuarios para el login).

**Explicación detallada de `PedidoService`**

Es el service más importante, porque maneja **dinero y stock**. Su regla principal: **no se confía en el navegador**. El frontend solo envía qué productos quiere y cuántos; el servidor pone los precios.

Constantes:
```java
public static final double IVA = 0.19;                // 19 %
public static final long ENVIO_GRATIS_DESDE = 25_000; // envío gratis desde $25.000 netos
public static final long COSTO_DESPACHO = 2_990;      // costo normal de envío
public static final List<String> ESTADOS = List.of("Confirmado", "En preparación", "En camino", "Entregado");
```

**Método `crear(datos, username)`**: el checkout, paso a paso.

1. **Une las líneas repetidas** del carrito. Si llegan dos líneas del producto 5, suma sus cantidades:
   ```java
   cantidades.merge(item.productoId(), item.cantidad(), Integer::sum);
   ```
2. Por cada producto:
   - Lo lee con `findByIdParaActualizar`, que **bloquea la fila** en MySQL (`SELECT ... FOR UPDATE`). Si dos clientes compran la última unidad al mismo tiempo, el segundo espera a que termine el primero y entonces ve el stock real.
   - Si no existe, responde **404**. Si `cantidad > stock`, responde **409** "Stock insuficiente para ...: quedan N."
   - Descuenta el stock: `producto.setStock(stock - cantidad)`.
   - Calcula el precio con descuento **desde la base de datos**: `precioConDescuento(precio, descuento)`, que redondea al peso igual que el frontend.
   - Arma un `DetallePedido` con una **copia** del nombre, la imagen y los precios, y suma el subtotal al neto.
3. Completa el pedido: código único `HH-xxxxx` (`nuevoCodigo()` usa `SecureRandom` y repite si el código ya existe), fecha actual, estado 1, usuario (si vino token) y los datos de despacho limpios (`trim`, correo en minúsculas, vacíos → `null`).
4. Calcula los montos:
   ```java
   pedido.setSubtotal(neto);
   pedido.setIva(calcularIva(neto));             // Math.round(neto * 0.19)
   pedido.setDespacho(calcularDespacho(neto));   // 0 si neto >= 25.000, si no 2.990
   pedido.setTotal(neto + iva + despacho);
   ```
5. Guarda el pedido (las líneas se guardan solas gracias a `cascade = ALL`) y devuelve un `PedidoResponse`.

Como el método tiene **`@Transactional`**, si el tercer producto no tiene stock, **se deshacen** también los descuentos de stock del primero y del segundo: no queda nada a medias. La prueba `elPedidoCalculaTotalesEnElServidorYDescuentaStock` lo comprueba.

**Otros métodos**

| Método | Qué hace |
|---|---|
| `listar()` | Todos los pedidos, del más nuevo al más antiguo (ADMIN) |
| `obtener(id)` | Un pedido o 404 |
| `deUsuario(id)` / `misPedidos(username)` | Historial de un usuario |
| `seguimiento(codigo)` | Solo el estado y las fechas, **sin datos personales** (es público) |
| `cambiarEstado(id, estado)` | Cambia el estado de 1 a 4 |
| `reporte()` | Suma las ventas, cuenta los pedidos por estado, calcula el ticket promedio y arma el ranking de productos más vendidos |
| `aRespuesta(pedido)` (privado) | Convierte la entidad en DTO |

**En resumen:** `PedidoService` concentra todas las reglas de una compra. El controlador solo dice "crea este pedido" y el service garantiza que los precios sean los reales, que no se venda más stock del que hay y que todo se guarde completo o no se guarde nada.

---

### Pregunta: Hacer una operación CRUD en Swagger.

**Respuesta:**

**¿Qué es Swagger?**

**Swagger UI** es una página web que se genera **automáticamente** a partir del código. Muestra todos los endpoints y permite **probarlos desde el navegador**. En este proyecto viene de la librería **springdoc-openapi** (`pom.xml` y `OpenApiConfig.java`).

**CRUD** son las cuatro operaciones básicas:

| Letra | Operación | Método HTTP | Endpoint |
|---|---|---|---|
| **C** | Create (crear) | `POST` | `/api/productos` |
| **R** | Read (leer) | `GET` | `/api/productos` y `/api/productos/{id}` |
| **U** | Update (actualizar) | `PUT` | `/api/productos/{id}` |
| **D** | Delete (eliminar) | `DELETE` | `/api/productos/{id}` |

**Antes de empezar**

1. MySQL corriendo: `docker compose up -d`.
2. Backend corriendo: `mvn spring-boot:run`.
3. Abrir **http://localhost:8080/swagger-ui.html**.

Se ven los grupos **Autenticación**, **Productos**, **Categorías**, **Pedidos**, **Usuarios** y **Reportes**. Los endpoints con **candado** 🔒 necesitan token.

Para usar un endpoint: se abre, se hace clic en **Try it out**, se completan los datos y se presiona **Execute**. Abajo aparece la respuesta (**Server response**).

---

**Paso 1 — Obtener el token (login)**

1. **Autenticación → `POST /api/auth/login`** → **Try it out**.
2. **Request body**:
   ```json
   {
     "username": "admin",
     "password": "admin123"
   }
   ```
3. **Execute**. Respuesta **200**:
   ```json
   {
     "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbiIs...",
     "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
     "tipo": "Bearer",
     "expiraEnSegundos": 86400,
     "username": "admin",
     "rol": "ADMIN",
     "usuario": { "id": 1, "username": "admin", "nombre": "Administrador HuertoHogar", "rol": "ADMIN", "...": "..." }
   }
   ```
4. **Copiar el valor de `token`** (sin las comillas). **No** copiar el `refreshToken`: ese no sirve para llamar a la API.

**Paso 2 — Autorizar Swagger**

1. Clic en **Authorize** 🔓 (arriba a la derecha).
2. En **bearerAuth (http, Bearer)** → **Value**, pegar el token **sin escribir "Bearer "** (Swagger lo agrega solo).
3. **Authorize** → **Close**.

---

**Paso 3 — C: Crear (`POST /api/productos`)**

1. **Productos → `POST /api/productos`** → **Try it out**.
2. **Request body**:
   ```json
   {
     "nombre": "Tomates Cherry",
     "descripcion": "Tomates dulces de invernadero.",
     "categoria": "Verduras Orgánicas",
     "precio": 1300,
     "descuento": 0,
     "stock": 20,
     "unidad": "kg",
     "origen": "Quillota",
     "imagenUrl": "img/pimentones.jpg"
   }
   ```
   No se envía `id`: lo asigna la base de datos. Son obligatorios `nombre`, `categoria`, `precio` y `stock`.
3. **Execute**. Respuesta **201 Created** con el producto y su **`id` nuevo**:
   ```json
   { "id": 10, "nombre": "Tomates Cherry", "categoria": "Verduras Orgánicas", "precio": 1300.0, "descuento": 0, "stock": 20, "...": "..." }
   ```
4. **Anotar el `id`** (por ejemplo, `10`).

> Si la categoría escrita no existe, `CatalogoService` la crea automáticamente (se ve en `GET /api/categorias`).

**Paso 4 — R: Leer (`GET`)**

- **`GET /api/productos`** → **Try it out** → **Execute**: devuelve **200** con todos los productos, incluido el nuevo.
- **`GET /api/productos/{id}`** con el `id` anotado: **200** con el producto.
- Filtro opcional: en `GET /api/productos`, escribir `Verduras Orgánicas` en **categoria**.

> Los `GET` no tienen candado: funcionan sin el Paso 2.

**Paso 5 — U: Actualizar (`PUT /api/productos/{id}`)**

1. **`PUT /api/productos/{id}`** → **Try it out** → en **id**, el número anotado.
2. **Request body**: el producto **completo**, con los cambios:
   ```json
   {
     "nombre": "Tomates Cherry",
     "descripcion": "Tomates dulces de invernadero.",
     "categoria": "Verduras Orgánicas",
     "precio": 1100,
     "descuento": 10,
     "stock": 15,
     "unidad": "kg",
     "origen": "Quillota",
     "imagenUrl": "img/pimentones.jpg"
   }
   ```
   > `PUT` reemplaza **todos** los campos: el que no se envía queda vacío (`null`).
3. **Execute** → **200** con `"precio": 1100.0`, `"descuento": 10` y `"stock": 15`. El cambio también se ve en la tienda.

**Paso 6 — D: Eliminar (`DELETE /api/productos/{id}`)**

1. **`DELETE /api/productos/{id}`** → **Try it out** → **id** → **Execute**.
2. Respuesta **204 No Content** (sin cuerpo): se eliminó.
3. Comprobación: `GET /api/productos/{id}` con el mismo id ahora responde **404** `{"error": "Producto no encontrado."}`.

---

**Resumen de respuestas**

| Paso | Operación | Código |
|---|---|---|
| 1 | Login | **200** + token |
| 3 | Crear | **201** + producto con `id` |
| 4 | Leer | **200** |
| 5 | Actualizar | **200** |
| 6 | Eliminar | **204** |
| 6 | Leer el eliminado | **404** |

**Si algo falla**

| Código | Causa | Solución |
|---|---|---|
| **401** en el login | Usuario o contraseña incorrectos | `admin` / `admin123` |
| **401** al crear, editar o eliminar | No se hizo **Authorize**, se pegó "Bearer " delante, el token venció (24 h) o se pegó el `refreshToken` | Repetir los Pasos 1 y 2 |
| **403** al crear, editar o eliminar | El token es de `cliente@gmail.com` (rol USER) | Repetir con `admin` |
| **400** con `"campos"` | Falta un campo obligatorio o un valor no es válido (precio negativo, descuento > 90...) | Leer el mensaje de cada campo |
| **400** "El formato de los datos enviados no es válido." | JSON mal escrito (falta una coma o una comilla) | Revisar el Request body |
| **404** | No existe un producto con ese `id` | Revisar con `GET /api/productos` |

**¿Cómo funciona por dentro?**

- springdoc revisa los controladores y publica la descripción **OpenAPI** en http://localhost:8080/v3/api-docs; Swagger UI dibuja la página a partir de ese JSON.
- `OpenApiConfig` define el esquema `bearerAuth`, que hace aparecer **Authorize**.
- `@SecurityRequirement(name = "bearerAuth")` pone el candado y hace que Swagger envíe el token.
- `@Operation(summary = ...)` y `@Tag(...)` ponen los títulos y los grupos.
- `SecurityConfig` deja públicas `/swagger-ui/**` y `/v3/api-docs/**`.

---

### Pregunta: Crear un token en el rol de usuarios.

**Respuesta:**

**¿Qué es un rol?**

Un **rol** indica **qué puede hacer** un usuario. Hay dos, definidos en `Rol.java`:

| Rol | Cuenta de prueba | Permisos |
|---|---|---|
| `ADMIN` | `admin` / `admin123` | Todo el panel: productos, categorías, pedidos, usuarios y reportes |
| `USER` | `cliente@gmail.com` / `cliente123` | Ver el catálogo, comprar, ver **sus** pedidos y editar **su** perfil |

El rol se guarda en la columna `rol` de la tabla `usuario` y **viaja dentro del token de acceso**. Así, en cada petición el backend sabe quién es el usuario y qué rol tiene sin consultar la base de datos.

Todo cliente que se registra en la tienda (`POST /api/auth/registro`) recibe **siempre** el rol `USER` (`UsuarioService.registrar` lo fija). Solo un ADMIN puede crear otro ADMIN, desde `POST /api/usuarios`.

**¿Cómo se crea el token con el rol? (código)**

1. **`AuthController.login`** pide a `AuthenticationManager` que compruebe el usuario (o correo) y la contraseña. Si son correctos, carga el `Usuario` y llama a `emitirTokens(usuario)`:
   ```java
   String rol = usuario.getRol().name();                       // "USER"
   jwtService.generateToken(usuario.getUsername(), rol);       // token de acceso con el rol
   jwtService.generateRefreshToken(usuario.getUsername());     // token de renovación (sin rol)
   ```
2. **`JwtService.construir`** arma el token:
   ```java
   Jwts.builder()
       .subject(username)            // "cliente@gmail.com"
       .claim("tipo", "access")      // tipo de token
       .issuedAt(ahora)
       .expiration(ahora + 24 horas)
       .claim("rol", "USER")         // solo en el token de acceso
       .signWith(secretKey)          // firma HS256 con jwt.secret
       .compact();
   ```
3. Cuando el token vuelve en una petición, **`JwtFilter`** lo valida, comprueba que sea de tipo `access`, lee `rol` y le dice a Spring que el usuario tiene `ROLE_USER`.
4. **`SecurityConfig`** decide con ese rol: las rutas con `hasRole("ADMIN")` responden **403** a un `USER`.

---

**Paso a paso en Swagger** (http://localhost:8080/swagger-ui.html)

**Paso 1 — Crear el token de rol USER (login)**

1. **`POST /api/auth/login`** → **Try it out**.
2. **Request body**:
   ```json
   {
     "username": "cliente@gmail.com",
     "password": "cliente123"
   }
   ```
3. **Execute**. Respuesta **200**:
   ```json
   {
     "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJjbGllbnRlQGdtYWlsLmNvbSIs...",
     "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
     "tipo": "Bearer",
     "expiraEnSegundos": 86400,
     "username": "cliente@gmail.com",
     "rol": "USER",
     "usuario": { "nombre": "Juan Pérez", "correo": "cliente@gmail.com", "rol": "USER", "...": "..." }
   }
   ```
   **`"rol": "USER"`** confirma que el token se creó con el rol de usuario.
4. **Copiar el valor de `token`**.

> **Otra forma:** registrar un cliente nuevo con `POST /api/auth/registro` (por ejemplo `{"nombre":"Ana Soto","correo":"ana@gmail.com","password":"Clave1234"}`, que responde **201**) y luego hacer login con ese correo y esa contraseña. El token también será de rol `USER`.

**Paso 2 — Ver qué hay dentro del token (opcional)**

Un JWT está **firmado**, no cifrado: su contenido se puede leer. En **https://jwt.io**, al pegar el token se ve:
```json
{
  "sub": "cliente@gmail.com",
  "tipo": "access",
  "iat": 1795524554,
  "exp": 1795528154,
  "rol": "USER"
}
```
- `sub`: el dueño del token. `tipo`: `access`. `rol`: su rol.
- `iat` / `exp`: creación y vencimiento (**24 horas** después), en segundos.

> Cualquiera puede **leer** el token, pero nadie puede **cambiarlo** (por ejemplo, poner `"rol": "ADMIN"`): la firma dejaría de coincidir y el backend respondería 401.

**Paso 3 — Autorizar Swagger con el token de USER**

**Authorize** 🔓 → pegar el token (sin "Bearer ") → **Authorize** → **Close**.

**Paso 4 — Comprobar el token (`GET /api/auth/me`)**

**Execute** → **200**:
```json
{ "id": 2, "username": "cliente@gmail.com", "nombre": "Juan Pérez", "correo": "cliente@gmail.com", "rol": "USER", "...": "..." }
```

**Paso 5 — Comprobar los permisos del rol USER**

| Prueba | Resultado con token USER | ¿Por qué? |
|---|---|---|
| `GET /api/productos` | **200** | El catálogo es público |
| `GET /api/usuarios/me` | **200** | Su propio perfil |
| `GET /api/pedidos/mis-pedidos` | **200** | Sus propios pedidos |
| `POST /api/productos` | **403** | Crear productos exige `ADMIN` |
| `GET /api/pedidos` | **403** | Ver todos los pedidos exige `ADMIN` |
| `GET /api/usuarios` | **403** | Administrar usuarios exige `ADMIN` |
| `GET /api/reportes/resumen` | **403** | Los reportes exigen `ADMIN` |

El **403** demuestra que el token **es válido** (si no, sería 401) pero que su rol **no tiene permiso**.

**Paso 6 — Comparar con un token de ADMIN**

1. Repetir el Paso 1 con `admin` / `admin123` → `"rol": "ADMIN"`.
2. **Authorize** → **Logout** → pegar el nuevo token → **Authorize**.
3. Ahora los endpoints que antes daban 403 responden **200 / 201 / 204**.

**Paso 7 — Renovar el token (opcional)**

Cuando el token de acceso vence (24 horas), no hace falta volver a escribir la contraseña:
1. **`POST /api/auth/refresh`** con `{"refreshToken": "<el refreshToken del login>"}`.
2. Responde **200** con un `token` y un `refreshToken` nuevos. El rol se vuelve a leer de la base de datos, así que si un admin le cambió el rol al usuario, el nuevo token ya trae el rol actualizado.

---

**Resumen**

| | Token de `cliente@gmail.com` | Token de `admin` |
|---|---|---|
| `rol` en el login y en el token | `USER` | `ADMIN` |
| `GET /api/auth/me`, `/api/usuarios/me`, `/api/pedidos/mis-pedidos` | 200 | 200 |
| `GET /api/productos` | 200 | 200 |
| Administrar productos, categorías, pedidos, usuarios y reportes | **403** | 200 / 201 / 204 |
| Sin token en una ruta protegida | 401 | 401 |

**Archivos que participan**

| Archivo | Qué hace con el rol |
|---|---|
| `model/Rol.java` | Define `ADMIN` y `USER` |
| `model/Usuario.java` | Guarda el rol en la columna `rol` (por defecto `USER`) |
| `service/UsuarioService.java` | El registro público siempre asigna `USER`; el admin puede asignar cualquier rol, pero no cambiarse el suyo |
| `config/DataInitializer.java` | Crea `admin` (ADMIN) y `cliente@gmail.com` (USER) si no existen |
| `security/CustomUserDetailsService.java` | Entrega el rol a Spring como `ROLE_ADMIN` / `ROLE_USER` durante el login |
| `controller/AuthController.java` | Crea los tokens con el rol (`emitirTokens`) en el login y en el refresh |
| `security/JwtService.java` | Guarda el rol en el claim `rol` y lo firma |
| `security/JwtFilter.java` | Lee el rol del token en cada petición |
| `security/SecurityConfig.java` | `hasRole("ADMIN")` / `authenticated()` según la ruta |

---

### Pregunta: ¿Dónde se conecta el frontend con el backend?

**Respuesta:**

La conexión ocurre en **cuatro puntos**: tres en el frontend y uno en el backend.

```
  Página React (ej. LoginPage.jsx)
        │ llama a login(...)
        ▼
  src/js/api.js  ──fetch('/api/auth/login')──▶  Vite (localhost:5173)
                                                  │ proxy de vite.config.js
                                                  ▼
                                        Backend Spring Boot (localhost:8080)
                                                  │ SecurityConfig (CORS + reglas)
                                                  ▼
                                        AuthController → UsuarioService → MySQL
```

**1. `vite.config.js` (frontend): el puente**

```js
server: {
  proxy: {
    '/api': 'http://localhost:8080',
  },
},
```

Toda petición del navegador a una ruta que empiece con `/api` la recibe el servidor de desarrollo de Vite (puerto **5173**) y la **reenvía** al backend (puerto **8080**). Así, el frontend escribe solo `/api/productos`, sin la dirección del backend. Si el backend cambiara de puerto, se modifica **solo esta línea**.

**2. `src/js/api.js` (frontend): el cliente de la API**

Es el **único archivo** del frontend que habla con el backend. Todas las llamadas pasan por la función `send`:

```js
async function send(path, method, body, token) {
  const headers = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'   // envía JSON
  if (token) headers.Authorization = `Bearer ${token}`                   // agrega el token JWT
  try {
    return await fetch(`/api${path}`, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) })
  } catch {
    throw new ApiError('No se pudo conectar con el servidor. Revisa que el backend esté encendido.', 0)
  }
}
```

- **`fetch('/api' + path)`** hace la petición HTTP. Por el proxy, termina en `http://localhost:8080/api/...`.
- Si hay sesión, agrega el header **`Authorization: Bearer <token>`**, que lee `JwtFilter` en el backend.
- Si el backend está apagado, `fetch` falla y aparece el mensaje "No se pudo conectar con el servidor".

Sobre `send` están:
- **`readResponse`**: convierte la respuesta en JSON. Si el código no es 2xx, lanza un `ApiError` con el mensaje `{"error": "..."}` que arma `GlobalExceptionHandler` en el backend.
- **`request`**: decide si la petición lleva token (`auth: false`, `true`, `'optional'` o `'silent'`). Si el backend responde **401**, llama a `/api/auth/refresh`, obtiene un token nuevo y repite la petición una vez. Si eso también falla, cierra la sesión y lleva a `/cuenta?sesion=expirada`.

Luego hay una función por cada endpoint del backend:

| Función de `api.js` | Endpoint del backend | Controlador |
|---|---|---|
| `login`, `register`, `verifySession` | `POST /api/auth/login`, `POST /api/auth/registro`, `GET /api/auth/me` | `AuthController` |
| `getProductos`, `createProducto`, `updateProducto`, `deleteProducto` | `/api/productos` | `ProductoController` |
| `getCategorias`, `createCategoria`, `updateCategoria`, `deleteCategoria` | `/api/categorias` | `CategoriaController` |
| `createPedido`, `getSeguimiento`, `getMisPedidos`, `getPedidos`, `updateEstadoPedido` | `/api/pedidos` | `PedidoController` |
| `updateMiPerfil`, `getUsuarios`, `getUsuario`, `createUsuario`, `updateUsuario`, `deleteUsuario`, `getHistorialUsuario` | `/api/usuarios` | `UsuarioController` (`/me`) y `AdminUsuarioController` (el resto) |
| `getResumenVentas` | `GET /api/reportes/resumen` | `ReporteController` |

Además, `toCatalogProduct` y `toOrder` traducen el JSON del backend (`nombre`, `precio`...) al formato que usan los componentes de la tienda, y `saveAuth` guarda el `token` y el `refreshToken` del login en `localStorage`.

**3. Las páginas y hooks (frontend): quién usa `api.js`**

Las páginas nunca llaman a `fetch` directamente; importan funciones de `api.js`:

| Archivo | Qué usa |
|---|---|
| `hooks/useProductos.js` | `getProductos`: catálogo, inicio, ofertas, detalle y panel de productos |
| `pages/LoginPage.jsx` | `login` |
| `pages/RegisterPage.jsx` | `register` |
| `pages/CheckoutPage.jsx` | `createPedido` |
| `pages/TrackingPage.jsx` | `getSeguimiento` |
| `pages/ProfilePage.jsx` | `getMisPedidos`, `updateMiPerfil`, `logout` |
| `pages/AdminProductFormPage.jsx`, `AdminProductsPage.jsx` | Crear, editar y eliminar productos |
| `pages/AdminCategoriesPage.jsx` | CRUD de categorías |
| `pages/AdminOrdersPage.jsx`, `AdminDashboardPage.jsx`, `AdminReportsPage.jsx` | Pedidos y reportes |
| `pages/AdminUsersPage.jsx`, `AdminUserFormPage.jsx`, `AdminUserHistoryPage.jsx` | Administración de usuarios |

Ejemplo en `LoginPage.jsx`:
```js
const session = await login(email.trim(), password)    // POST /api/auth/login
onNavigate(session.rol === 'admin' ? '/admin' : '/')   // ADMIN al panel, cliente a la tienda
```

**4. El backend: qué permite la conexión**

- **`SecurityConfig.java`**: la configuración **CORS** autoriza al origen `app.cors-origins` (`http://localhost:5173`, definido en `application.yml`) a llamar a la API con `GET, POST, PUT, PATCH, DELETE, OPTIONS` y cualquier header (incluido `Authorization`). En desarrollo, el proxy de Vite hace que el navegador no lo necesite, pero sí haría falta si el frontend llamara directo a `http://localhost:8080`.
- **`JwtFilter.java`**: lee el header `Authorization: Bearer <token>` que envía `api.js`.
- **Los controladores** (`@RequestMapping("/api/...")`): reciben la petición en las mismas rutas que usa `api.js`.

**Ejemplo completo: ver el catálogo**

1. `CatalogPage` usa `useCatalogo()` → `useProductos()` → `getProductos()`.
2. `api.js` ejecuta `fetch('/api/productos')`, sin token porque es público.
3. Vite reenvía a `http://localhost:8080/api/productos`.
4. `SecurityConfig` lo permite (`GET /api/productos/**` es `permitAll`).
5. `ProductoController.listar()` → `CatalogoService.listarProductos()` → `ProductoRepository.findAll()` → MySQL.
6. El backend responde una lista JSON; `toCatalogProduct` la adapta y React dibuja las tarjetas.

**Para comprobarlo:** con el frontend abierto, presiona **F12** → pestaña **Red** (*Network*) → recarga la página. Aparecen las peticiones a `/api/productos` y `/api/categorias` con código **200** y su respuesta JSON.

---

### Pregunta: En Swagger, ¿me puedes ingresar un producto?

**Respuesta:**

Sí. Ingresar un producto es la operación **`POST /api/productos`**. Como modifica el catálogo, **solo la puede hacer un usuario con rol ADMIN**, así que primero hay que obtener su token.

**Antes de empezar**

1. MySQL corriendo: `docker compose up -d`.
2. Backend corriendo: `mvn spring-boot:run` (esperar a que aparezca `Started DemoApplication`).
3. Abrir **http://localhost:8080/swagger-ui.html**.

---

**Paso 1 — Iniciar sesión como administrador**

1. Grupo **Autenticación** → **`POST /api/auth/login`** → **Try it out**.
2. **Request body**:
   ```json
   {
     "username": "admin",
     "password": "admin123"
   }
   ```
3. **Execute**. Respuesta **200** con `"rol": "ADMIN"`.
4. Copiar el valor del campo **`token`** (sin comillas). **No** copiar el `refreshToken`.

**Paso 2 — Autorizar Swagger**

1. Botón **Authorize** 🔓, arriba a la derecha.
2. En **Value**, pegar el token **sin escribir "Bearer "**.
3. **Authorize** → **Close**. El candado queda cerrado 🔒.

**Paso 3 — Ingresar el producto**

1. Grupo **Productos** → **`POST /api/productos`** (tiene candado) → **Try it out**.
2. Borrar el ejemplo que trae Swagger y pegar:
   ```json
   {
     "nombre": "Paltas Hass",
     "descripcion": "Paltas cremosas de la zona central, ideales para el pan y las ensaladas.",
     "categoria": "Frutas Frescas",
     "precio": 3500,
     "descuento": 15,
     "stock": 30,
     "unidad": "kg",
     "origen": "Quillota",
     "practicas": "Riego tecnificado y cosecha manual en su punto de madurez.",
     "impacto": "Producción local que reduce el transporte.",
     "imagenUrl": "img/manzanas-fuji.png"
   }
   ```
3. **Execute**.

**Respuesta esperada: `201 Created`**

```json
{
  "id": 10,
  "nombre": "Paltas Hass",
  "descripcion": "Paltas cremosas de la zona central, ideales para el pan y las ensaladas.",
  "categoria": "Frutas Frescas",
  "precio": 3500.0,
  "descuento": 15,
  "stock": 30,
  "unidad": "kg",
  "origen": "Quillota",
  "practicas": "Riego tecnificado y cosecha manual en su punto de madurez.",
  "impacto": "Producción local que reduce el transporte.",
  "imagenUrl": "img/manzanas-fuji.png"
}
```

El **`id`** lo asigna MySQL (puede ser otro número). El código **201** significa "recurso creado".

---

**Qué significa cada campo**

Los campos y sus reglas están en `dto/ProductoRequest.java`:

| Campo | ¿Obligatorio? | Regla | Ejemplo |
|---|---|---|---|
| `nombre` | **Sí** | Hasta 120 caracteres | `"Paltas Hass"` |
| `categoria` | **Sí** | Hasta 60 caracteres. Si no existe, **se crea sola** | `"Frutas Frescas"` |
| `precio` | **Sí** | Número ≥ 0, en pesos | `3500` |
| `stock` | **Sí** | Entero ≥ 0 | `30` |
| `descuento` | No (0 si se omite) | Entero de 0 a 90 (porcentaje) | `15` → se vende a $2.975 |
| `descripcion`, `practicas`, `impacto` | No | Hasta 500 caracteres cada uno | |
| `unidad` | No | Hasta 40 caracteres | `"kg"`, `"frasco 500 g"` |
| `origen` | No | Hasta 120 caracteres | `"Quillota"` |
| `imagenUrl` | No | Ruta de una imagen **del frontend** | Ver la lista de abajo |
| `id` | **No se envía** | Lo asigna la base de datos; si se envía, se ignora | |

Las imágenes disponibles en el frontend son: `img/manzanas-fuji.png`, `img/naranjas.jpg`, `img/platanos.jpg`, `img/zanahorias.png`, `img/espinaca.png`, `img/pimentones.jpg`, `img/miel-organica.png`, `img/quinoa.jpg` y `img/leche.jpg`. Son las mismas que se pueden elegir en el formulario del panel de administración.

Las categorías iniciales son **Frutas Frescas**, **Verduras Orgánicas**, **Productos Orgánicos** y **Productos Lácteos**. Si se escribe una nueva (por ejemplo `"Frutos Secos"`), `CatalogoService.asegurarCategoria` la crea automáticamente.

---

**Paso 4 — Comprobar que se ingresó**

- **En Swagger:** `GET /api/productos/{id}` con el `id` de la respuesta → **200** con el producto. O `GET /api/productos` → aparece al final de la lista.
- **En la tienda:** abrir http://localhost:5173/catalogo (con el frontend corriendo) → aparece "Paltas Hass" con su 15 % de descuento. También aparece en **Ofertas** y en el panel **/admin/productos**.
- **En MySQL** (opcional):
  ```bash
  docker exec -it huertohogar-mysql mysql -uhuerto -phuerto123 huertohogar -e "SELECT id, nombre, precio, stock FROM producto;"
  ```

---

**¿Qué pasa por dentro?**

```
Swagger ──POST /api/productos + Authorization: Bearer <token>──▶ JwtFilter
                                                                  │ token válido, rol ADMIN
                                                                  ▼
                                                     SecurityConfig: hasRole("ADMIN") ✔
                                                                  ▼
                                    ProductoController.crear(@Valid ProductoRequest)
                                                                  │ valida los campos (si no cumplen → 400)
                                                                  ▼
                                    CatalogoService.crearProducto(datos)
                                                                  │ asegurarCategoria(...) → crea la categoría si falta
                                                                  │ aplicar(...) → copia los datos al Producto
                                                                  ▼
                                    ProductoRepository.save(p) → INSERT INTO producto ... (MySQL)
                                                                  ▼
Swagger ◀────────────── 201 Created + producto con su id ─────────┘
```

---

**Si algo falla**

| Respuesta | Causa | Solución |
|---|---|---|
| **401** `"Debes iniciar sesión o tu sesión expiró."` | No se hizo **Authorize**, se pegó "Bearer " delante, se pegó el `refreshToken` o el token venció (24 horas) | Repetir los Pasos 1 y 2 |
| **403** `"No tienes permisos para realizar esta acción."` | El token es de `cliente@gmail.com` (rol USER) | Iniciar sesión con `admin` |
| **400** con `"campos"`, por ejemplo `{"campos": {"precio": "El precio no puede ser negativo."}}` | Falta un campo obligatorio o un valor no cumple la regla | Corregir el campo que indica el mensaje |
| **400** `"El formato de los datos enviados no es válido."` | JSON mal escrito (falta una coma o una comilla, o hay texto en `precio`) | Revisar el Request body |
| Error de conexión / no carga Swagger | El backend no está corriendo | `mvn spring-boot:run` |

---

### Pregunta: ¿Dónde filtra el backend las peticiones del frontend?

**Respuesta:**

El filtrado lo hace **Spring Security**, principalmente en dos archivos de la carpeta `security/`:

| Archivo | Qué filtra |
|---|---|
| **`JwtFilter.java`** | **Quién** hace la petición: lee y valida el token JWT |
| **`SecurityConfig.java`** | **Qué puede hacer**: decide, ruta por ruta, si la petición pasa (o responde 401/403). También aplica el **CORS** |

Después, ya dentro del controlador, hay dos "filtros" más de los datos: las **validaciones de los DTO** (`@Valid`) y **`GlobalExceptionHandler`**, que convierte cualquier error en un JSON ordenado.

**El recorrido de una petición**

Toda petición pasa por una **cadena de filtros** (*filter chain*) antes de llegar al controlador. Si un filtro la rechaza, nunca llega al controlador.

```
Petición del frontend (ej. POST /api/productos + Authorization: Bearer <token>)
   │
   ▼
① Filtro CORS (SecurityConfig.cors)        ¿viene de un origen permitido (localhost:5173)?
   │                                          no → el navegador bloquea la respuesta
   ▼
② JwtFilter                                 ¿trae un token válido de tipo "access"?
   │                                          sí → marca al usuario como autenticado con su rol
   │                                          no → sigue, pero como anónimo
   ▼
③ Reglas de SecurityConfig                  ¿esta ruta permite a este usuario?
   │  (authorizeHttpRequests)                 anónimo en ruta protegida → 401
   │                                          rol insuficiente          → 403
   ▼
④ Controlador + @Valid                      ¿los datos del JSON son válidos?
   │                                          no → 400 con "campos"
   ▼
⑤ Service                                   ¿cumple las reglas de negocio? (stock, correo repetido...)
   │                                          no → ApiException (404 / 409 / 400)
   ▼
   Respuesta OK (200 / 201 / 204)

   Cualquier error de ④ o ⑤ → GlobalExceptionHandler → {"error": "..."}
```

---

**1. `JwtFilter.java`: identifica al usuario**

```java
@Component
public class JwtFilter extends OncePerRequestFilter {   // se ejecuta UNA vez por cada petición

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");          // lee el header
        if (authHeader != null && authHeader.startsWith("Bearer ")
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                Claims claims = jwtService.parse(authHeader.substring(7));  // valida firma y vencimiento
                String rol = claims.get("rol", String.class);
                if (JwtService.esDeTipo(claims, JwtService.TIPO_ACCESS) && claims.getSubject() != null && rol != null) {
                    var authToken = new UsernamePasswordAuthenticationToken(claims.getSubject(), null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + rol)));
                    SecurityContextHolder.getContext().setAuthentication(authToken);  // usuario autenticado
                }
            } catch (JwtException | IllegalArgumentException e) {
                SecurityContextHolder.clearContext();                    // token malo → anónimo
            }
        }
        filterChain.doFilter(request, response);                         // pasa al siguiente filtro
    }
}
```

- Extiende **`OncePerRequestFilter`**: Spring garantiza que se ejecute una sola vez por petición.
- **No rechaza nada por sí mismo**: solo *identifica*. Si el token es válido, guarda al usuario y su rol (`ROLE_ADMIN` o `ROLE_USER`) en el **`SecurityContextHolder`**. Si falta o es inválido, deja la petición como **anónima**.
- Acepta solo tokens de tipo **`access`**. Un `refreshToken` usado como Bearer se ignora.
- La línea **`filterChain.doFilter(request, response)`** es la que deja seguir la petición. Sin ella, ninguna petición llegaría al controlador.

**2. `SecurityConfig.java`: decide si la petición pasa**

**a) Pone `JwtFilter` en la cadena:**
```java
.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
```
Ejecuta `JwtFilter` **antes** del filtro estándar de Spring, así cuando se revisan las reglas ya se sabe quién es el usuario.

**b) Filtra el origen (CORS):**
```java
.cors(cors -> cors.configurationSource(request -> {
    CorsConfiguration config = new CorsConfiguration();
    config.setAllowedOrigins(corsOrigins);    // http://localhost:5173 (app.cors-origins)
    config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    config.setAllowedHeaders(List.of("*"));
    return config;
}))
```
Solo las páginas de los orígenes permitidos pueden leer las respuestas desde el navegador.

**c) Filtra por ruta y rol.** Las reglas se evalúan **de arriba hacia abajo** y gana la primera que coincide:
```java
.authorizeHttpRequests(auth -> auth
        .requestMatchers("/error").permitAll()
        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/registro", "/api/auth/refresh").permitAll()
        .requestMatchers(HttpMethod.GET, "/api/productos/**", "/api/categorias/**").permitAll()
        .requestMatchers("/api/productos/**", "/api/categorias/**").hasRole("ADMIN")
        .requestMatchers(HttpMethod.POST, "/api/pedidos").permitAll()
        .requestMatchers(HttpMethod.GET, "/api/pedidos/seguimiento/**").permitAll()
        .requestMatchers(HttpMethod.GET, "/api/pedidos/mis-pedidos").authenticated()
        .requestMatchers("/api/pedidos/**", "/api/reportes/**").hasRole("ADMIN")
        .requestMatchers("/api/usuarios/me").authenticated()
        .requestMatchers("/api/usuarios/**").hasRole("ADMIN")
        .anyRequest().authenticated()
)
```

| Regla | Significado |
|---|---|
| `permitAll()` | Pasa cualquiera, con o sin token |
| `authenticated()` | Necesita un token válido, de cualquier rol |
| `hasRole("ADMIN")` | Necesita un token válido **con rol ADMIN** |

> El orden importa: `GET /api/productos/**` es `permitAll` y está **antes** que `/api/productos/**` con `hasRole("ADMIN")`. Por eso ver productos es público, pero crear, editar o eliminar (POST, PUT, DELETE) exige ADMIN.

**d) Responde cuando rechaza:**
```java
.exceptionHandling(ex -> ex
        .authenticationEntryPoint((req, res, e) ->
                escribirError(res, 401, "Debes iniciar sesión o tu sesión expiró."))
        .accessDeniedHandler((req, res, e) ->
                escribirError(res, 403, "No tienes permisos para realizar esta acción.")))
```
- **401**: la ruta pide token y la petición llegó como anónima (sin token, vencido o falso).
- **403**: hay token válido, pero el rol no alcanza.

**e) Sin sesiones ni CSRF:**
```java
.csrf(csrf -> csrf.disable())
.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
```
Cada petición se filtra **solo con su token**; el servidor no recuerda nada entre peticiones.

---

**3. Después de los filtros: validación de datos**

Si la petición pasó la seguridad, el controlador revisa **el contenido**:
```java
public Producto crear(@Valid @RequestBody ProductoRequest datos) { ... }
```
`@Valid` aplica las reglas del DTO (`@NotBlank`, `@Min`, `@Max`, `@Email`...). Si alguna falla, el método **no se ejecuta** y `GlobalExceptionHandler` responde **400**:
```json
{ "error": "El precio no puede ser negativo.", "campos": { "precio": "El precio no puede ser negativo." } }
```

Por último, los **services** aplican reglas de negocio (stock suficiente, correo no repetido, categoría sin productos...) y lanzan `ApiException` con 404, 409 o 400.

---

**Ejemplos: qué pasa con cada petición**

| Petición del frontend | ① CORS | ② JwtFilter | ③ SecurityConfig | Resultado |
|---|---|---|---|---|
| `GET /api/productos` sin token | ✔ | anónimo | `permitAll` ✔ | **200** |
| `POST /api/productos` sin token | ✔ | anónimo | `hasRole("ADMIN")` ✘ | **401** |
| `POST /api/productos` con token de cliente | ✔ | `ROLE_USER` | `hasRole("ADMIN")` ✘ | **403** |
| `POST /api/productos` con token de admin y precio `-1` | ✔ | `ROLE_ADMIN` | ✔ | **400** (lo frena `@Valid`) |
| `POST /api/productos` con token de admin y datos correctos | ✔ | `ROLE_ADMIN` | ✔ | **201** |
| `GET /api/pedidos/mis-pedidos` con token vencido | ✔ | anónimo | `authenticated()` ✘ | **401** → el frontend renueva el token y reintenta |

**Archivos que participan**

| Archivo | Papel en el filtrado |
|---|---|
| `security/JwtFilter.java` | Lee el token e identifica al usuario y su rol |
| `security/JwtService.java` | Verifica la firma, el vencimiento y el tipo del token (`parse`, `esDeTipo`) |
| `security/SecurityConfig.java` | CORS, orden de los filtros, reglas por ruta y rol, respuestas 401/403 |
| `application.yml` (`app.cors-origins`, `jwt.secret`) | Origen permitido y clave para verificar tokens |
| `dto/*Request.java` + `@Valid` en los controladores | Validan el contenido del JSON |
| `exception/GlobalExceptionHandler.java` | Convierte los rechazos de validación y de negocio en `{"error": "..."}` |

---

### Pregunta: En el sitio web, ¿cómo se evita que un usuario (cliente) entre como admin escribiendo la URL?

**Respuesta:**

Si un cliente con sesión iniciada escribe a mano `http://localhost:5173/admin` (o `/admin/productos`, `/admin/usuarios`...), **no puede entrar**. Hay **dos capas de protección**, una en el frontend y otra en el backend:

| Capa | Dónde | Qué hace |
|---|---|---|
| 1. Frontend | `ProtectedAdmin` en `App.jsx` | Antes de mostrar el panel, le pregunta al backend el rol real. Si no es ADMIN, muestra "Acceso restringido" |
| 2. Backend | `SecurityConfig` + `JwtFilter` | Aunque alguien lograra ver el panel, **todos sus datos** vienen de endpoints que responden **403** a un token USER |

La capa importante es la **2**: el frontend corre en el navegador del usuario y se puede manipular, pero el backend no.

---

**Capa 1 — Frontend: `ProtectedAdmin` (`src/App.jsx`)**

Todas las rutas del panel están en el objeto `adminRoutes`:
```js
const adminRoutes = {
  '/admin': ['Dashboard - HuertoHogar', 'Resumen general', AdminDashboardPage],
  '/admin/productos': [..., AdminProductsPage],
  '/admin/usuarios': [..., AdminUsersPage],
  // ... todas las rutas /admin/...
}
```

Cuando la URL es una de ellas, `App` **no** muestra la página directamente, sino que la envuelve en `ProtectedAdmin`:
```js
if (adminRoute) {
  const [, title, Page] = adminRoute
  return <ProtectedAdmin title={title} Page={Page} />
}
```

`ProtectedAdmin` decide si deja entrar:
```js
function ProtectedAdmin({ title, Page }) {
  // Sin token → 'login'. Con token → 'checking' (hay que preguntarle al backend).
  const [status, setStatus] = useState(() => (getSession()?.token ? 'checking' : 'login'))

  useEffect(() => {
    if (status !== 'checking') return undefined
    let active = true
    verifySession()                                    // GET /api/auth/me con el token
      .then((session) => {
        if (!active) return
        if (!session) setStatus('login')               // token inválido → sin sesión
        else setStatus(session.rol === 'admin' ? 'ok' : 'forbidden')
      })
      .catch(() => active && setStatus('offline'))     // backend apagado
    return () => { active = false }
  }, [status])

  useEffect(() => {
    if (status === 'login') window.location.replace('/cuenta')   // sin sesión → al login
  }, [status])

  if (status === 'checking') return <p>Verificando sesión…</p>
  if (status === 'offline') return <p>No se pudo conectar con el servidor...</p>
  if (status === 'forbidden') return <AccesoRestringido />       // cliente → pantalla 403
  if (status !== 'ok') return null                    // nunca dibuja el panel si no es admin
  return <PanelAdmin title={title}><Page /></PanelAdmin>
}

// Pantalla para un cliente que intenta entrar al panel (restricción por rol).
function AccesoRestringido() {
  const session = getSession()
  return (
    <>
      <CabeceraSitio />
      <main className="container not-found">
        <span className="section-kicker">403</span>
        <h2 className="serif">Acceso restringido</h2>
        <p role="alert">Esta sección es solo para administradores. Tu cuenta ({session?.username}) tiene rol Cliente.</p>
        <a className="btn-checkout" href="/">Volver a la tienda</a>
      </main>
      <PieSitio />
    </>
  )
}
```

Paso a paso:

1. **¿Hay token?** Si no hay sesión → `login` → redirige a **`/cuenta`** (login).
2. **Hay token** → muestra "Verificando sesión…" y llama a **`verifySession()`**, que hace `GET /api/auth/me` al backend.
3. El backend lee el token, busca al usuario en MySQL y responde con su **rol real**.
4. Si el rol es `ADMIN` → `ok` → dibuja el panel. Si es `USER` → `forbidden` → muestra la pantalla **"Acceso restringido"** (403) con el botón **Volver a la tienda**.
5. Mientras se verifica, o si se deniega, el panel **nunca se dibuja**.

**¿Por qué no basta con leer el rol guardado en el navegador?**

La sesión se guarda en `localStorage` (`sesion_activa`), y cualquiera puede editarla con **F12 → Aplicación → Local Storage** y cambiar `"rol": "cliente"` por `"rol": "admin"`. Por eso `ProtectedAdmin` **no confía en ese valor**: siempre le pregunta al backend con `verifySession()`, y además `verifySession` **sobrescribe** la sesión guardada con el rol que respondió el servidor:

```js
export async function verifySession() {
  if (!getSession()?.token) return null
  const usuario = await request('/auth/me', { auth: 'silent' })   // el backend dice el rol real
  const next = { ...getSession(), ...toSessionUser(usuario) }     // corrige el rol falsificado
  setSession(next)
  return next
}
```

La prueba del frontend `el rol lo decide el backend: un rol "admin" falsificado en localStorage se corrige` (`src/test/sesion-jwt.test.jsx`) comprueba justamente este caso.

**¿Y si falsifica el token?**

Tampoco sirve. El rol viaja **dentro del token**, que está **firmado** con `jwt.secret`. Si alguien cambia `"rol": "USER"` por `"rol": "ADMIN"` en el token, la firma deja de coincidir: `JwtService.parse` lo rechaza, `/api/auth/me` responde **401** y la sesión se cierra.

---

**Capa 2 — Backend: la protección real**

Aunque alguien modificara el código JavaScript en su navegador para saltarse `ProtectedAdmin`, el panel **quedaría vacío**, porque cada dato del panel viene de un endpoint que el backend protege en `SecurityConfig`:

```java
.requestMatchers("/api/productos/**", "/api/categorias/**").hasRole("ADMIN")   // escritura del catálogo
.requestMatchers("/api/pedidos/**", "/api/reportes/**").hasRole("ADMIN")        // todos los pedidos y reportes
.requestMatchers("/api/usuarios/**").hasRole("ADMIN")                           // administrar usuarios
```

| Página del panel | Endpoint que usa | Con token de cliente |
|---|---|---|
| `/admin` (dashboard) | `GET /api/reportes/resumen`, `GET /api/pedidos` | **403** |
| `/admin/ordenes` | `GET /api/pedidos`, `PUT /api/pedidos/{id}/estado` | **403** |
| `/admin/productos` (crear, editar, eliminar) | `POST/PUT/DELETE /api/productos` | **403** |
| `/admin/categorias` | `POST/PUT/DELETE /api/categorias` | **403** |
| `/admin/usuarios` | `GET/POST/PUT/DELETE /api/usuarios` | **403** |
| `/admin/reportes` | `GET /api/reportes/resumen` | **403** |

El rol que revisa `hasRole("ADMIN")` lo pone `JwtFilter` a partir del **token firmado**, no de lo que diga el navegador. Por eso un cliente no puede ver ni modificar datos de administración **de ninguna forma**: ni por la URL, ni editando `localStorage`, ni llamando a la API con Postman o Swagger.

---

**Cómo probarlo**

1. Iniciar sesión en la tienda con `cliente@gmail.com` / `cliente123`.
2. Escribir en la barra de direcciones **`http://localhost:5173/admin`** y presionar Enter.
3. Resultado: aparece un momento "Verificando sesión…" y luego la pantalla **"403 · Acceso restringido"**: "Esta sección es solo para administradores. Tu cuenta (cliente@gmail.com) tiene rol Cliente.", con el botón **Volver a la tienda**. El panel no se muestra.
4. Probar con otras rutas: `/admin/usuarios`, `/admin/productos/nuevo`... Todas muestran la misma pantalla.
5. **Sin sesión** (después de cerrar sesión), `/admin` redirige a **`/cuenta`** (login).
6. **Prueba extra:** F12 → **Aplicación** → **Local Storage** → `sesion_activa` → cambiar `"rol":"cliente"` por `"rol":"admin"` → ir a `/admin`. Tampoco entra: el backend responde que el rol es `USER` y la sesión se corrige.
7. **En Swagger:** con el token de `cliente@gmail.com`, `GET /api/usuarios` responde **403**.

**Archivos que participan**

| Archivo | Papel |
|---|---|
| Frontend `src/App.jsx` (`adminRoutes`, `ProtectedAdmin`) | Envuelve todas las rutas `/admin`, verifica el rol con el backend y redirige |
| Frontend `src/js/api.js` (`verifySession`) | Llama a `GET /api/auth/me` y corrige el rol guardado |
| Backend `controller/AuthController.java` (`/me`) | Devuelve el usuario y su rol real desde MySQL |
| Backend `security/JwtService.java` / `JwtFilter.java` | Verifican la firma del token y extraen el rol |
| Backend `security/SecurityConfig.java` | `hasRole("ADMIN")` en todos los endpoints del panel → 403 a un cliente |

---

### Pregunta: En tus modelos, ¿hay algunas reglas de negocio?

**Respuesta:**

**Sí, pero pocas y simples.** En este backend los modelos (`model/`) se encargan sobre todo de **representar los datos** (las tablas), y las reglas de negocio importantes están en los **services**. Aun así, los modelos sí contienen reglas de **cinco tipos**:

1. **Restricciones de datos** en las columnas (`@Column`): obligatorio, único, largo máximo.
2. **Valores por defecto**: el rol y el estado inicial.
3. **Valores permitidos**: el enum `Rol`.
4. **Comportamiento automático**: `@PrePersist` y `agregarDetalle`.
5. **Reglas de las relaciones**: `cascade`, `orphanRemoval` y la copia de datos en `DetallePedido`.

---

**1. Restricciones de datos (`@Column`)**

Hibernate las convierte en restricciones de la tabla en MySQL (`NOT NULL`, `UNIQUE`, `VARCHAR(n)`). La **base de datos** las hace cumplir, aunque un service tuviera un error.

| Modelo | Regla | Código |
|---|---|---|
| `Usuario` | El usuario de login **no se repite** y es obligatorio | `@Column(unique = true, nullable = false) private String username;` |
| `Usuario` | **No pueden existir dos cuentas con el mismo correo** | `@Column(unique = true, length = 120) private String correo;` |
| `Usuario` | La contraseña es obligatoria y cabe un hash BCrypt | `@Column(nullable = false, length = 100) private String password;` |
| `Producto` | Todo producto tiene **nombre y precio** | `@Column(nullable = false)` en `nombre` y `precio` |
| `Categoria` | **No hay dos categorías con el mismo nombre**; máximo 60 caracteres | `@Column(unique = true, nullable = false, length = 60)` |
| `Pedido` | Cada pedido tiene un **código público único** (`HH-48213`) | `@Column(unique = true, nullable = false, length = 12) private String codigo;` |
| `Pedido` | Un pedido siempre tiene fecha, cliente, dirección (calle, región, comuna) y montos | `@Column(nullable = false)` en esos campos |
| `DetallePedido` | Toda línea tiene producto, nombre, precios, cantidad y subtotal | `@Column(nullable = false)` |
| `DetallePedido` | Una línea **no puede existir sin su pedido** | `@ManyToOne(optional = false)` |

Si se rompe una de estas reglas (por ejemplo, insertar un correo repetido), MySQL rechaza el `INSERT` y `GlobalExceptionHandler` responde **409** "Los datos entran en conflicto con un registro existente."

**2. Valores por defecto**

```java
// Usuario.java
private Rol rol = Rol.USER;      // toda cuenta nueva es cliente, salvo que se indique otra cosa

// Pedido.java
private Integer estado = 1;      // todo pedido nuevo parte como "Confirmado"
```

Son reglas de negocio: **"un usuario nuevo no es administrador"** y **"un pedido nace confirmado"**. Por seguridad, `UsuarioService.registrar` y `PedidoService.crear` además lo fijan explícitamente.

**3. Valores permitidos: el enum `Rol`**

```java
public enum Rol {
    ADMIN,
    USER
}

// Usuario.java
@Enumerated(EnumType.STRING)
@Column(nullable = false, length = 20)
private Rol rol = Rol.USER;
```

Regla: **un usuario solo puede ser `ADMIN` o `USER`**. Es imposible guardar un rol inventado o mal escrito (`"Admin"`, `"SUPERUSER"`): Java no compila, y si llega por JSON, la conversión falla con **400**. `EnumType.STRING` lo guarda como texto, así que agregar un rol nuevo en el futuro no desordena los existentes.

**4. Comportamiento automático**

**a) Fecha de registro automática (`Usuario`)**
```java
@PrePersist                     // JPA lo ejecuta justo antes del primer INSERT
void alCrear() {
    if (fechaRegistro == null) fechaRegistro = LocalDateTime.now();
}
```
Regla: **toda cuenta guarda cuándo se creó**, sin que ningún service tenga que acordarse de ponerla.

**b) Agregar una línea al pedido (`Pedido`)**
```java
public void agregarDetalle(DetallePedido detalle) {
    detalle.setPedido(this);     // la línea apunta a este pedido
    detalles.add(detalle);       // y el pedido incluye la línea
}
```
Regla: **una línea siempre queda unida a su pedido en los dos sentidos**. Si solo se hiciera `detalles.add(detalle)`, la columna `pedido_id` quedaría vacía y MySQL rechazaría la línea. Por eso `PedidoService` usa `pedido.agregarDetalle(...)` y no la lista directamente.

**5. Reglas de las relaciones**

**a) Las líneas viven y mueren con su pedido**
```java
@OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
private List<DetallePedido> detalles = new ArrayList<>();
```
- `cascade = ALL`: al guardar o borrar el pedido, se guardan o borran sus líneas.
- `orphanRemoval = true`: una línea que se quita de la lista se borra de la base. **No pueden quedar líneas huérfanas**.

**b) Un pedido puede existir sin cuenta**
```java
@ManyToOne(fetch = FetchType.LAZY)        // sin optional = false
@JoinColumn(name = "usuario_id")
private Usuario usuario;                   // null = compra sin cuenta
```
Regla: **se puede comprar sin registrarse**, y si se elimina una cuenta, sus pedidos se conservan (`usuario` queda en `null`) para no perder las ventas en los reportes.

**c) La boleta no cambia aunque cambie el producto (`DetallePedido`)**
```java
@Column(nullable = false) private Long productoId;     // solo el id, NO una relación @ManyToOne
@Column(nullable = false) private String nombre;       // copia del nombre
private String imagenUrl;                              // copia de la imagen
@Column(nullable = false) private Long precioOriginal; // copia del precio de lista
@Column(nullable = false) private Long precioUnitario; // copia del precio cobrado
```
Regla: **una compra registra el precio al que se vendió**. Si mañana el admin sube el precio o elimina el producto, las boletas antiguas siguen mostrando lo que realmente se pagó. Por eso `productoId` es un número suelto y no una relación: si fuera `@ManyToOne` hacia `Producto`, no se podría eliminar un producto ya vendido.

---

**¿Qué reglas NO están en los modelos?**

Las reglas que necesitan **consultar otros datos** o **tomar decisiones** están en los services, no en las entidades:

| Regla de negocio | Dónde está |
|---|---|
| El precio con descuento, el IVA del 19 % y el despacho de $2.990 (gratis desde $25.000) | `PedidoService` |
| No vender más de lo que hay en stock, y descontarlo al comprar | `PedidoService.crear` |
| Generar un código de pedido que no exista | `PedidoService.nuevoCodigo` |
| El registro público siempre crea rol `USER` | `UsuarioService.registrar` |
| La contraseña debe tener 8 caracteres, con letras y números | `UsuarioService.validarPassword` (y `@Pattern` en `RegistroRequest`) |
| El admin no puede eliminarse ni cambiarse el rol a sí mismo | `UsuarioService.eliminar` / `actualizar` |
| No eliminar una categoría que tiene productos | `CatalogoService.eliminarCategoria` |
| Renombrar una categoría actualiza sus productos | `CatalogoService.actualizarCategoria` |
| Descuento de 0 a 90 %, precio y stock no negativos | `ProductoRequest` (validaciones del DTO) |

**¿Por qué se reparte así?** Es la arquitectura en capas de Spring:

| Capa | Tipo de regla |
|---|---|
| **`model/`** | Reglas **del dato en sí**: qué campos son obligatorios o únicos, valores por defecto, cómo se relacionan las tablas. Se cumplen siempre, incluso a nivel de MySQL |
| **`dto/`** | Reglas **de la entrada**: formato y rangos de lo que envía el frontend (`@Email`, `@Min`, `@Max`) |
| **`service/`** | Reglas **del negocio**: cálculos, decisiones y validaciones que necesitan consultar la base de datos |

Así, los modelos quedan simples (datos con getters y setters, al estilo de un modelo "anémico", que es lo habitual en Spring), y toda la lógica de la tienda queda junta y fácil de encontrar en los services.

**En resumen (reglas en los modelos):** sí hay reglas en los modelos (unicidad del usuario, el correo, la categoría y el código del pedido; campos obligatorios; rol por defecto `USER`; estado inicial "Confirmado"; solo dos roles posibles; fecha de registro automática; líneas siempre unidas a su pedido; boleta con precios congelados; compra sin cuenta). Pero las reglas que hacen funcionar la tienda (precios, stock, IVA, despacho, permisos especiales) están en los **services**.

---

### Pregunta: En Swagger, ¿me puedes agregar un producto y una categoría para ese producto?

**Respuesta:**

Sí. Se hace en **dos operaciones**, en este orden:

1. **Crear la categoría** → `POST /api/categorias`
2. **Crear el producto en esa categoría** → `POST /api/productos`, con el mismo nombre de categoría en el campo `categoria`

Las dos operaciones modifican el catálogo, así que **requieren un token de ADMIN**.

> **Cómo se relacionan:** el producto guarda el **nombre** de su categoría (campo `categoria` de `Producto`), no su `id`. Por eso, al crear el producto se escribe el nombre exacto de la categoría. No importan las mayúsculas: `CatalogoService.asegurarCategoria` la busca con `findByNombreIgnoreCase` y usa el nombre tal como está guardado.

**Antes de empezar**

1. MySQL corriendo: `docker compose up -d`.
2. Backend corriendo: `mvn spring-boot:run`.
3. Abrir **http://localhost:8080/swagger-ui.html**.

---

**Paso 1 — Iniciar sesión como administrador**

1. **Autenticación → `POST /api/auth/login`** → **Try it out**.
2. **Request body**:
   ```json
   {
     "username": "admin",
     "password": "admin123"
   }
   ```
3. **Execute** → **200**. Copiar el valor de **`token`**.

**Paso 2 — Autorizar Swagger**

**Authorize** 🔓 → pegar el token **sin "Bearer "** → **Authorize** → **Close**.

---

**Paso 3 — Crear la categoría (`POST /api/categorias`)**

1. Grupo **Categorías** → **`POST /api/categorias`** → **Try it out**.
2. **Request body**:
   ```json
   {
     "nombre": "Frutos Secos",
     "descripcion": "Nueces, almendras y otros frutos secos naturales, sin sal ni azúcar añadida."
   }
   ```
   | Campo | ¿Obligatorio? | Regla (`CategoriaRequest`) |
   |---|---|---|
   | `nombre` | **Sí** | Hasta 60 caracteres. **No se puede repetir** |
   | `descripcion` | No | Hasta 300 caracteres |
3. **Execute**. Respuesta **201 Created**:
   ```json
   {
     "id": 5,
     "nombre": "Frutos Secos",
     "descripcion": "Nueces, almendras y otros frutos secos naturales, sin sal ni azúcar añadida.",
     "cantidadProductos": 0
   }
   ```
   `cantidadProductos` es **0** porque todavía no tiene productos. El `id` puede ser otro número.

**Paso 4 — Crear el producto en esa categoría (`POST /api/productos`)**

1. Grupo **Productos** → **`POST /api/productos`** → **Try it out**.
2. **Request body**, con **`"categoria": "Frutos Secos"`**, el mismo nombre del Paso 3:
   ```json
   {
     "nombre": "Almendras Naturales",
     "descripcion": "Almendras enteras sin tostar, ricas en proteínas y grasas saludables.",
     "categoria": "Frutos Secos",
     "precio": 6500,
     "descuento": 10,
     "stock": 25,
     "unidad": "bolsa 500 g",
     "origen": "Valle de Aconcagua",
     "practicas": "Cosecha mecánica de bajo impacto y secado natural al sol.",
     "impacto": "Producción nacional que evita importaciones de larga distancia.",
     "imagenUrl": "img/quinoa.jpg"
   }
   ```
   Son obligatorios `nombre`, `categoria`, `precio` y `stock`.
3. **Execute**. Respuesta **201 Created**:
   ```json
   {
     "id": 10,
     "nombre": "Almendras Naturales",
     "categoria": "Frutos Secos",
     "precio": 6500.0,
     "descuento": 10,
     "stock": 25,
     "unidad": "bolsa 500 g",
     "...": "..."
   }
   ```
   Con el 10 % de descuento, en la tienda se vende a **$5.850**.

---

**Paso 5 — Comprobar que quedaron unidos**

**a) La categoría ahora cuenta el producto:** **`GET /api/categorias`** → **Execute**:
```json
[
  { "id": 1, "nombre": "Frutas Frescas", "...": "..." },
  { "id": 5, "nombre": "Frutos Secos", "descripcion": "Nueces, almendras...", "cantidadProductos": 1 },
  "..."
]
```
`cantidadProductos` pasó de **0** a **1**.

**b) Filtrar los productos de la categoría:** **`GET /api/productos`** → en **categoria** escribir `Frutos Secos` → **Execute** → aparece solo "Almendras Naturales".

**c) En la tienda** (con el frontend corriendo):
- http://localhost:5173/categorias → aparece la categoría **Frutos Secos** con su producto.
- http://localhost:5173/catalogo → aparece "Almendras Naturales"; también en **/ofertas**, porque tiene descuento.
- Panel **/admin/categorias** → "Frutos Secos" con **1** producto; el botón eliminar queda deshabilitado.

---

**¿Qué pasa por dentro?**

```
POST /api/categorias {"nombre":"Frutos Secos"}
   → CategoriaController.crear → CatalogoService.crearCategoria
       ¿existe "Frutos Secos" (sin importar mayúsculas)? sí → 409 / no → INSERT INTO categoria
   ← 201 {"id": 5, "cantidadProductos": 0}

POST /api/productos {"categoria":"Frutos Secos", ...}
   → ProductoController.crear → CatalogoService.crearProducto → aplicar(...)
       asegurarCategoria("Frutos Secos") → la encuentra y usa su nombre guardado
       INSERT INTO producto (... categoria = 'Frutos Secos' ...)
   ← 201 {"id": 10, "categoria": "Frutos Secos", ...}

GET /api/categorias
   → CatalogoService.aRespuesta → countByCategoriaIgnoreCase("Frutos Secos") = 1
```

> **Atajo:** si en el Paso 4 se escribe una categoría que **todavía no existe**, `asegurarCategoria` **la crea automáticamente** (sin descripción). Así, el Paso 3 se podría omitir. Se hace en dos pasos para que la categoría tenga su descripción y para mostrar los dos endpoints.

---

**Si algo falla**

| Respuesta | Causa | Solución |
|---|---|---|
| **401** | No se hizo **Authorize**, se pegó "Bearer " delante, o el token venció | Repetir los Pasos 1 y 2 |
| **403** | El token es de `cliente@gmail.com` (rol USER) | Iniciar sesión con `admin` |
| **409** `"Ya existe una categoría con ese nombre."` | "Frutos Secos" ya fue creada (por ejemplo, en una prueba anterior) | Usar otro nombre o seguir directo al Paso 4 con esa categoría |
| **400** con `"campos"` | Falta un campo obligatorio o un valor no es válido (nombre vacío, precio negativo, descuento > 90) | Corregir según el mensaje |
| El producto quedó en otra categoría | Se escribió distinto el nombre (por ejemplo, "Frutos secos." con punto) | Editarlo con `PUT /api/productos/{id}` |

**Para deshacer la prueba**

1. **`DELETE /api/productos/{id}`** con el `id` del producto → **204**.
2. **`DELETE /api/categorias/{id}`** con el `id` de la categoría → **204**.

El orden importa: si se intenta borrar primero la categoría, responde **409** "No se puede eliminar: hay productos asociados a esta categoría." (`CatalogoService.eliminarCategoria`).

---

### Pregunta: ¿El admin tiene un sistema de gestión de usuarios? Si lo tiene, crea un usuario y muestra que se ve en Swagger.

**Respuesta:**

**Sí.** El administrador tiene un **CRUD completo de usuarios**: listar, ver uno, crear (con el rol que elija), editar, eliminar y ver el historial de compras de cada usuario. Existe en las dos partes del proyecto:

| Parte | Dónde |
|---|---|
| **Backend** | `controller/AdminUsuarioController.java` + `service/UsuarioService.java`, rutas `/api/usuarios` (grupo "Administración de usuarios" en Swagger) |
| **Frontend** | Panel `/admin/usuarios` (`AdminUsersPage`), `/admin/usuarios/nuevo` y `/admin/usuarios/editar` (`AdminUserFormPage`), `/admin/usuarios/historial` (`AdminUserHistoryPage`) |

**Endpoints de gestión de usuarios** (todos requieren token de **ADMIN**, salvo `/me`):

| Método | Ruta | Qué hace | Respuesta |
|---|---|---|---|
| GET | `/api/usuarios` | Lista todos los usuarios (sin contraseñas) | 200 |
| GET | `/api/usuarios/{id}` | Ver un usuario | 200 / 404 |
| GET | `/api/usuarios/{id}/pedidos` | Historial de compras del usuario | 200 |
| POST | `/api/usuarios` | **Crear un usuario** con rol `ADMIN` o `USER` | 201 / 409 si el correo existe |
| PUT | `/api/usuarios/{id}` | Editar (la contraseña es opcional; vacía = no se cambia) | 200 |
| DELETE | `/api/usuarios/{id}` | Eliminar (sus pedidos se conservan sin cuenta) | 204 |
| GET / PUT | `/api/usuarios/me` | Ver o editar **el propio perfil** (cualquier rol) | 200 |

**Reglas de negocio** (`UsuarioService`):
- El **correo es único** y pasa a ser el **usuario de login** (`username`). Se guarda en minúsculas.
- La contraseña es **obligatoria al crear**: mínimo 8 caracteres, con letras y números. Se guarda encriptada con **BCrypt**.
- **Ninguna respuesta incluye la contraseña** (`UsuarioResponse`).
- El admin **no puede eliminar su propia cuenta** ni **cambiarse su propio rol** mientras tiene la sesión activa (409).
- Al eliminar un usuario, sus pedidos **se conservan** para los reportes (`PedidoRepository.desvincularUsuario`).
- Desde el registro público solo se crean clientes (`USER`); **solo el admin puede crear otro ADMIN**.

---

**Paso a paso en Swagger: crear un usuario y verlo** (http://localhost:8080/swagger-ui.html)

**Paso 1 — Iniciar sesión como administrador**

1. **Autenticación → `POST /api/auth/login`** → **Try it out**.
2. **Request body**:
   ```json
   {
     "username": "admin",
     "password": "admin123"
   }
   ```
3. **Execute** → **200**. Copiar el valor de **`token`**.

**Paso 2 — Autorizar Swagger**

**Authorize** 🔓 → pegar el token **sin "Bearer "** → **Authorize** → **Close**.

**Paso 3 — Crear el usuario (`POST /api/usuarios`)**

1. Grupo **Administración de usuarios** → **`POST /api/usuarios`** → **Try it out**.
2. **Request body**:
   ```json
   {
     "nombre": "María González",
     "correo": "maria.gonzalez@gmail.com",
     "password": "Huerto2026",
     "telefono": "987123456",
     "direccion": "Av. Los Leones 456, Providencia",
     "rol": "USER"
   }
   ```
   | Campo | ¿Obligatorio? | Regla (`UsuarioAdminRequest` / `UsuarioService`) |
   |---|---|---|
   | `nombre` | **Sí** | De 3 a 100 caracteres |
   | `correo` | **Sí** | Formato de correo válido; **no se puede repetir**. Será su usuario de login |
   | `password` | **Sí al crear** | Mínimo 8 caracteres, con letras y números |
   | `telefono` | No | Vacío, o de 8 a 15 dígitos (puede empezar con `+`) |
   | `direccion` | No | Hasta 200 caracteres |
   | `rol` | **Sí** | `"USER"` (cliente) o `"ADMIN"` (administrador) |
3. **Execute**. Respuesta **201 Created**:
   ```json
   {
     "id": 3,
     "username": "maria.gonzalez@gmail.com",
     "nombre": "María González",
     "correo": "maria.gonzalez@gmail.com",
     "telefono": "987123456",
     "direccion": "Av. Los Leones 456, Providencia",
     "rol": "USER",
     "fechaRegistro": "2026-11-26T15:42:10.123"
   }
   ```
   - El **`username`** es el correo.
   - **No aparece la contraseña**: se guardó encriptada y nunca se devuelve.
   - `fechaRegistro` la puso sola `@PrePersist` en `Usuario`.
   - **Anotar el `id`** (puede ser otro número).

**Paso 4 — Ver el usuario en Swagger**

*Ver la lista completa:* **`GET /api/usuarios`** → **Try it out** → **Execute** → **200**:
```json
[
  { "id": 1, "username": "admin", "nombre": "Administrador HuertoHogar", "rol": "ADMIN", "...": "..." },
  { "id": 2, "username": "cliente@gmail.com", "nombre": "Juan Pérez", "rol": "USER", "...": "..." },
  { "id": 3, "username": "maria.gonzalez@gmail.com", "nombre": "María González", "rol": "USER", "...": "..." }
]
```
María aparece en la lista junto a las cuentas de demostración.

*Ver solo ese usuario:* **`GET /api/usuarios/{id}`** → en **id** escribir `3` → **Execute** → **200** con sus datos.

*Ver su historial de compras:* **`GET /api/usuarios/{id}/pedidos`** → **200** `[]` (lista vacía, todavía no compra nada).

**Paso 5 — Comprobar que el usuario funciona (opcional)**

1. **`POST /api/auth/login`** con:
   ```json
   { "username": "maria.gonzalez@gmail.com", "password": "Huerto2026" }
   ```
2. Respuesta **200** con `"rol": "USER"`: la cuenta creada por el admin ya puede iniciar sesión.
3. También puede entrar en la tienda (http://localhost:5173/cuenta) y verá su perfil en **/perfil**.

**Paso 6 — Verlo en el panel del sitio**

Con el frontend corriendo, entrar como `admin` y abrir **http://localhost:5173/admin/usuarios**: María aparece en la tabla con los botones **Editar**, **Historial** y **×** (eliminar). Con el botón **＋ Crear usuario** se hace lo mismo del Paso 3, pero con un formulario.

---

**Otras operaciones (opcional)**

*Editar el usuario (`PUT /api/usuarios/{id}`)*, por ejemplo para hacerlo administrador:
```json
{
  "nombre": "María González",
  "correo": "maria.gonzalez@gmail.com",
  "password": "",
  "telefono": "987123456",
  "direccion": "Av. Los Leones 456, Providencia",
  "rol": "ADMIN"
}
```
`"password": ""` significa **no cambiar la contraseña**. Respuesta **200** con `"rol": "ADMIN"`. Al volver a iniciar sesión, su token traerá el rol nuevo.

*Eliminar el usuario (`DELETE /api/usuarios/{id}`)* → **204**. Luego `GET /api/usuarios/{id}` responde **404** "Usuario no encontrado."

---

**¿Qué pasa por dentro al crear?**

```
POST /api/usuarios + Authorization: Bearer <token admin>
   → JwtFilter: token válido, ROLE_ADMIN
   → SecurityConfig: "/api/usuarios/**" hasRole("ADMIN") ✔
   → AdminUsuarioController.crear(@Valid UsuarioAdminRequest)     ← valida nombre, correo, teléfono, rol (400 si falla)
   → UsuarioService.crear(datos)
        normalizarCorreo → "maria.gonzalez@gmail.com"
        validarCorreoLibre → ¿ya existe? → 409
        validarPassword   → 8+ caracteres, letras y números → si no, 400
        username = correo; password = BCrypt("Huerto2026")
        aplicarDatosAdmin → nombre, correo, teléfono, dirección, rol
        usuarioRepository.save(u) → INSERT INTO usuario (fecha_registro por @PrePersist)
   ← 201 UsuarioResponse (sin contraseña)
```

---

**Si algo falla**

| Respuesta | Causa | Solución |
|---|---|---|
| **401** | No se hizo **Authorize**, el token venció o se pegó con "Bearer " delante | Repetir los Pasos 1 y 2 |
| **403** | El token es de `cliente@gmail.com` (rol USER): un cliente no puede gestionar usuarios | Iniciar sesión con `admin` |
| **409** `"Este correo ya se encuentra registrado."` | Ya existe una cuenta con ese correo | Usar otro correo |
| **400** `"La contraseña es obligatoria."` | `password` vacío al crear | Enviar una contraseña |
| **400** `"La contraseña debe tener al menos 8 caracteres e incluir letras y números."` | Contraseña débil (por ejemplo `"12345678"`) | Usar letras y números, como `Huerto2026` |
| **400** con `"campos"` | Nombre muy corto, correo mal escrito, teléfono inválido o falta `rol` | Corregir según el mensaje |
| **400** `"El formato de los datos enviados no es válido."` | `rol` con un valor que no existe (por ejemplo `"admin"` en minúsculas o `"SUPER"`) | Usar exactamente `"USER"` o `"ADMIN"` |
| **409** al editar o eliminar | El admin intenta cambiarse su propio rol o eliminar su propia cuenta | Hacerlo desde otra cuenta de administrador |

---

### Pregunta: En el frontend, ¿dónde está el código que impide entrar a una página sin los privilegios necesarios?

**Respuesta:**

El código principal está en **`src/App.jsx`**, en el componente **`ProtectedAdmin`**. Además hay otras protecciones en varios archivos. Todas usan el **rol que confirma el backend** (`verifySession` → `GET /api/auth/me`).

| # | Archivo | Qué protege |
|---|---|---|
| 1 | `src/App.jsx` → `adminRoutes` + `ProtectedAdmin` | **Todas las páginas `/admin/...`**: solo entra un ADMIN |
| 2 | `src/js/api.js` → `verifySession` | Confirma con el backend el rol real y corrige el guardado |
| 3 | `src/pages/ProfilePage.jsx` | `/perfil`: solo con sesión iniciada |
| 4 | `src/components/CabeceraSitio.jsx` | El menú: solo muestra "Panel admin" a un admin |
| 5 | `src/pages/LoginPage.jsx` | Después del login, cada rol va a su vista |
| 6 | `src/pages/AdminUsersPage.jsx` y `AdminUserFormPage.jsx` | El admin no puede eliminarse ni cambiarse el rol a sí mismo |
| 7 | `src/js/api.js` → `request` / `expireSession` | Si el token ya no sirve, cierra la sesión y lleva al login |

---

**1. `src/App.jsx`: el guardia de las rutas de administración**

**a) Todas las páginas del panel están en un solo mapa, separado de las públicas:**
```js
const adminRoutes = {
  '/admin': ['Dashboard - HuertoHogar', 'Resumen general', AdminDashboardPage],
  '/admin/ordenes': [..., AdminOrdersPage],
  '/admin/productos': [..., AdminProductsPage],
  '/admin/productos/nuevo': [..., () => <AdminProductFormPage />],
  '/admin/categorias': [..., AdminCategoriesPage],
  '/admin/usuarios': [..., AdminUsersPage],
  '/admin/reportes': [..., AdminReportsPage],
  // ... 13 rutas en total
}
```

**b) `App` nunca muestra una página del panel directamente: siempre la envuelve en `ProtectedAdmin`:**
```js
function App() {
  const path = window.location.pathname.replace(/\/+$/, '') || '/'
  const adminRoute = adminRoutes[path]          // ¿la URL es del panel?
  ...
  if (adminRoute) {
    const [, title, Page] = adminRoute
    return <ProtectedAdmin title={title} Page={Page} />   // pasa por el guardia
  }
  ...
}
```

**c) `ProtectedAdmin` decide si deja entrar:**
```js
// El panel exige una sesión de administrador. El rol NO se toma de localStorage (se podría falsificar desde el
// navegador): se le pregunta al backend con el token (GET /api/auth/me).
function ProtectedAdmin({ title, Page }) {
  const [status, setStatus] = useState(() => (getSession()?.token ? 'checking' : 'login'))

  useEffect(() => {
    if (status !== 'checking') return undefined
    let active = true
    verifySession()
      .then((session) => {
        if (!active) return
        if (!session) setStatus('login')
        else setStatus(session.rol === 'admin' ? 'ok' : 'forbidden')
      })
      .catch(() => active && setStatus('offline'))
    return () => { active = false }
  }, [status])

  useEffect(() => {
    // Sin sesión válida: a iniciar sesión.
    if (status === 'login') window.location.replace('/cuenta')
  }, [status])

  if (status === 'checking') return <main ...><p role="status">Verificando sesión…</p></main>
  if (status === 'offline') return <main ...><p role="alert">No se pudo conectar con el servidor...</p></main>
  if (status === 'forbidden') return <AccesoRestringido />
  if (status !== 'ok') return null
  return <PanelAdmin title={title}><Page /></PanelAdmin>
}
```

| Estado | Cuándo | Qué se ve |
|---|---|---|
| `login` | No hay token, o el backend dice que ya no es válido (401) | Nada, y redirige a **`/cuenta`** |
| `checking` | Hay token y se está preguntando al backend | "Verificando sesión…" |
| `forbidden` | El backend dice que el rol es USER (cliente) | La pantalla **"403 · Acceso restringido"** (componente `AccesoRestringido`) con el botón **Volver a la tienda** |
| `offline` | El backend no responde | "No se pudo conectar con el servidor..." |
| `ok` | El backend confirmó rol ADMIN | El panel (`PanelAdmin`) con la página |

Puntos clave:
- `window.location.replace(...)` **reemplaza** la página en el historial: con el botón "Atrás" no se vuelve a la ruta protegida.
- El panel **nunca se dibuja** mientras no se confirme el rol ADMIN.
- La prueba `src/test/acceso-restringido.test.jsx` comprueba que un cliente en `/admin` ve "Acceso restringido" y no el panel.

**2. `src/js/api.js` → `verifySession`: el rol lo decide el backend**

```js
export async function verifySession() {
  if (!getSession()?.token) return null
  try {
    const usuario = await request('/auth/me', { auth: 'silent' })   // el backend responde el rol real
    const current = getSession()
    if (!current) return null
    const next = { ...current, ...toSessionUser(usuario) }        // sobrescribe el rol guardado
    setSession(next)
    return next
  } catch (err) {
    if (err.status === 401) {                                     // token inválido o vencido
      clearSession()
      return null
    }
    throw err
  }
}
```
Y `toSessionUser` traduce el rol del backend al de la tienda:
```js
rol: usuario.rol === 'ADMIN' ? 'admin' : 'cliente',
```
Aunque alguien edite `localStorage` y ponga `"rol": "admin"`, `verifySession` lo **reemplaza** por el rol que dice el servidor. La prueba `el rol lo decide el backend: un rol "admin" falsificado en localStorage se corrige` (`src/test/sesion-jwt.test.jsx`) lo comprueba.

**3. `src/pages/ProfilePage.jsx`: `/perfil` requiere sesión**

```js
const [session, setSessionState] = useState(getSession)

useEffect(() => {
  if (!session) window.location.replace('/cuenta')   // sin sesión → al login
}, [session])

if (!session) {
  return null                                        // no dibuja el perfil
}
```
Además, la sección "Mis pedidos" solo se muestra a los clientes:
```js
{!adminMode && session.rol === 'cliente' && <MisPedidos />}
```
Sus datos vienen de `GET /api/pedidos/mis-pedidos` y `PUT /api/usuarios/me`, que el backend protege con `authenticated()`.

**4. `src/components/CabeceraSitio.jsx`: el menú según el rol**

```js
{!session && <li><a href="/cuenta">Mi cuenta</a></li>}                      // sin sesión
{session?.rol === 'admin' && <li><a href="/admin">Panel admin</a></li>}    // solo admin
...
{session && session.rol !== 'admin' && <a href="/perfil">Hola, {session.nombre?.split(' ')[0] || 'cliente'}</a>}
{session && <button onClick={logout}>Salir</button>}
```
Esto **oculta** el enlace al panel a los clientes. **No es una protección por sí sola**: solo esconde el botón. Si alguien escribe `/admin` a mano, lo detiene `ProtectedAdmin` (punto 1).

**5. `src/pages/LoginPage.jsx`: cada rol a su vista**

```js
const session = await login(email.trim(), password)
onNavigate(session.rol === 'admin' ? '/admin' : '/')   // admin → panel; cliente → tienda
```

**6. Protecciones dentro del panel: el admin no puede quitarse sus propios privilegios**

`src/pages/AdminUsersPage.jsx`, en la tabla de usuarios:
```js
const isCurrentUser = String(session?.id) === String(user.id)   // ¿es la fila del admin conectado?
```
Se usa para **deshabilitar el botón eliminar** de su propia cuenta.

`src/pages/AdminUserFormPage.jsx`, en el formulario de edición:
```js
const isEditingSelf = edit && String(session?.id) === String(existing.id)
...
rol: isEditingSelf ? existing.rol : String(form.get('role')),   // no envía un rol distinto para sí mismo
...
<select id="user-role" name="role" ... disabled={isEditingSelf}>   // selector de rol bloqueado
<button className="btn btn-danger" onClick={remove} disabled={isEditingSelf}>Eliminar usuario</button>
```
El backend aplica la misma regla en `UsuarioService` (responde **409**), por si alguien la salta desde el navegador.

**7. `src/js/api.js` → `request` / `expireSession`: sesión vencida**

```js
function expireSession(status) {
  clearSession()
  window.location.assign('/cuenta?sesion=expirada')
  return new ApiError('Tu sesión expiró. Inicia sesión otra vez.', status)
}
```
Si una página que requiere sesión (`auth: true`) recibe **401** y el token no se puede renovar con `/api/auth/refresh`, se cierra la sesión y se lleva al login con el aviso "Tu sesión expiró. Inicia sesión otra vez." (que muestra `LoginPage`).

---

**Importante: el frontend no es la protección real**

Todo este código corre **en el navegador del usuario**, que puede modificarlo (F12, extensiones, editar `localStorage`). Por eso el frontend solo **oculta y redirige** para que la experiencia sea correcta. La protección real está en el **backend**:

| Frontend (experiencia) | Backend (seguridad real) |
|---|---|
| `ProtectedAdmin` muestra "Acceso restringido" a un cliente que entra a `/admin` | `SecurityConfig`: `hasRole("ADMIN")` en `/api/usuarios/**`, `/api/pedidos/**`, `/api/reportes/**` y escritura de productos y categorías → **403** |
| `verifySession` corrige un rol falsificado | El rol viaja en el **token firmado**; un token modificado → **401** |
| El botón eliminar se deshabilita en la cuenta propia | `UsuarioService.eliminar` / `actualizar` → **409** |
| `ProfilePage` redirige sin sesión | `/api/usuarios/me` y `/api/pedidos/mis-pedidos` con `authenticated()` → **401** |

Aunque alguien se saltara el código del frontend, el panel quedaría **vacío**, porque el backend no le entrega ningún dato de administración.

**Cómo probarlo**

1. Sin sesión, abrir `http://localhost:5173/admin` → redirige a **`/cuenta`**.
2. Sin sesión, abrir `http://localhost:5173/perfil` → redirige a **`/cuenta`**.
3. Con `cliente@gmail.com` / `cliente123`, abrir `/admin/usuarios` → "Verificando sesión…" y luego la pantalla **"Acceso restringido"**. El menú tampoco muestra "Panel admin".
4. Con `admin` / `admin123`, abrir `/admin/usuarios` → se ve el panel. En la fila propia, el botón eliminar está deshabilitado; al editar la propia cuenta, el selector de rol está bloqueado.

---

### Pregunta: Muéstrame el modelo de categoría con sus productos.

**Respuesta:**

La relación usa dos entidades de `model/`: **`Categoria`** y **`Producto`**. Una categoría tiene **muchos productos** y cada producto pertenece a **una categoría** (relación **uno a muchos**, 1:N).

La particularidad de este proyecto es **cómo se unen**: el producto **no guarda el `id`** de la categoría, sino su **nombre** (columna `categoria` de tipo texto). La relación se mantiene por código en `CatalogoService`, no con una clave foránea.

**Diagrama**

```
┌─────────────────────────────┐              ┌──────────────────────────────────┐
│          categoria          │              │             producto             │
├─────────────────────────────┤              ├──────────────────────────────────┤
│ id          BIGINT  PK      │              │ id           BIGINT  PK          │
│ nombre      VARCHAR(60)     │ 1 ───── N    │ nombre       VARCHAR(255) NOT NULL│
│             UNIQUE NOT NULL │◀─────────────│ categoria    VARCHAR(255)        │
│ descripcion VARCHAR(300)    │  por nombre  │ precio       DOUBLE      NOT NULL│
└─────────────────────────────┘              │ descuento    INT                 │
                                             │ stock        INT                 │
                                             │ descripcion  VARCHAR(500)        │
                                             │ unidad, origen, imagen_url       │
                                             │ practicas, impacto VARCHAR(500)  │
                                             └──────────────────────────────────┘

  producto.categoria = categoria.nombre   (ej. "Frutas Frescas")
```

---

**Código del modelo `Categoria.java`**

```java
// Categoria del catalogo ("Frutas Frescas", "Verduras Organicas"...).
// Cada producto guarda el nombre de su categoria; al renombrar una categoria se actualizan sus productos.
@Entity                                                     // tabla "categoria"
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)    // id autoincremental
    private Long id;

    @Column(unique = true, nullable = false, length = 60)  // no se repite, obligatoria, hasta 60 caracteres
    private String nombre;

    @Column(length = 300)                                  // opcional, hasta 300 caracteres
    private String descripcion;

    // getters y setters...
}
```

**Código del modelo `Producto.java`** (la parte que lo une con la categoría)

```java
@Entity                                                     // tabla "producto"
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    private String categoria;      // ← NOMBRE de su categoría, por ejemplo "Frutas Frescas"

    @Column(nullable = false)
    private Double precio;

    private Integer descuento;     // 0 a 90 %
    private Integer stock;
    // descripcion, unidad, origen, practicas, impacto, imagenUrl...
    // getters y setters...
}
```

> La categoría **no tiene** una lista `List<Producto> productos` ni el producto tiene un `@ManyToOne Categoria`. La unión es solo `producto.categoria` (texto) = `categoria.nombre`.

---

**¿Cómo se mantiene la relación? (`CatalogoService` y `ProductoRepository`)**

Como no hay clave foránea, el service se encarga de que todo quede consistente:

| Regla | Código |
|---|---|
| **Al crear o editar un producto, su categoría siempre existe.** Si no existe, se crea; si existe con otras mayúsculas, se usa el nombre guardado | `CatalogoService.asegurarCategoria(nombre)` |
| **Contar los productos de una categoría** | `ProductoRepository.countByCategoriaIgnoreCase(nombre)` |
| **Listar los productos de una categoría** | `ProductoRepository.findByCategoriaIgnoreCase(nombre)` |
| **Renombrar una categoría actualiza todos sus productos** | `ProductoRepository.renombrarCategoria(anterior, nuevo)` |
| **No se puede eliminar una categoría con productos** (409) | `CatalogoService.eliminarCategoria(id)` |
| **Al arrancar, toda categoría usada por un producto existe en la tabla** | `ProductoInitializer.run()` |

```java
// CatalogoService: garantiza que la categoría del producto exista
public String asegurarCategoria(String nombre) {
    return categoriaRepository.findByNombreIgnoreCase(nombre)
            .map(Categoria::getNombre)                    // existe → usa su nombre guardado
            .orElseGet(() -> {                            // no existe → la crea
                Categoria c = new Categoria();
                c.setNombre(nombre);
                return categoriaRepository.save(c).getNombre();
            });
}

// ProductoRepository: renombrar en cascada
@Modifying
@Query("update Producto p set p.categoria = :nuevo where lower(p.categoria) = lower(:anterior)")
int renombrarCategoria(@Param("anterior") String anterior, @Param("nuevo") String nuevo);
```

**Cómo se ve la cantidad de productos en la respuesta:** el DTO `CategoriaResponse` agrega `cantidadProductos`, calculado al momento:
```java
private CategoriaResponse aRespuesta(Categoria c) {
    return new CategoriaResponse(c.getId(), c.getNombre(), c.getDescripcion(),
            productoRepository.countByCategoriaIgnoreCase(c.getNombre()));
}
```

---

**Los datos reales al arrancar**

`ProductoInitializer` carga 9 productos repartidos en 4 categorías:

| Categoría | Productos | Cantidad |
|---|---|---|
| **Frutas Frescas** | Manzanas Fuji, Naranjas Valencia, Plátanos Cavendish | 3 |
| **Verduras Orgánicas** | Zanahorias Orgánicas, Espinacas Frescas, Pimientos Tricolores | 3 |
| **Productos Orgánicos** | Miel Orgánica, Quinua Orgánica | 2 |
| **Productos Lácteos** | Leche Entera | 1 |

---

**Verlo en Swagger** (http://localhost:8080/swagger-ui.html, sin token: es público)

**a) Las categorías con su cantidad de productos — `GET /api/categorias`:**
```json
[
  { "id": 1, "nombre": "Frutas Frescas",      "descripcion": null, "cantidadProductos": 3 },
  { "id": 4, "nombre": "Productos Lácteos",   "descripcion": null, "cantidadProductos": 1 },
  { "id": 3, "nombre": "Productos Orgánicos", "descripcion": null, "cantidadProductos": 2 },
  { "id": 2, "nombre": "Verduras Orgánicas",  "descripcion": null, "cantidadProductos": 3 }
]
```
(Ordenadas por nombre. Los `id` pueden variar.)

**b) Los productos de una categoría — `GET /api/productos?categoria=Frutas Frescas`:**
```json
[
  { "id": 1, "nombre": "Manzanas Fuji",      "categoria": "Frutas Frescas", "precio": 1200.0, "descuento": 10, "stock": 32, "unidad": "kg", "...": "..." },
  { "id": 2, "nombre": "Naranjas Valencia",  "categoria": "Frutas Frescas", "precio": 1000.0, "descuento": 0,  "stock": 26, "unidad": "kg", "...": "..." },
  { "id": 3, "nombre": "Plátanos Cavendish", "categoria": "Frutas Frescas", "precio": 800.0,  "descuento": 15, "stock": 40, "unidad": "kg", "...": "..." }
]
```

**Verlo en MySQL**

```bash
docker exec -it huertohogar-mysql mysql -uhuerto -phuerto123 huertohogar
```
```sql
-- Las dos tablas
DESCRIBE categoria;
DESCRIBE producto;

-- Cada categoría con sus productos (la unión es por nombre)
SELECT c.nombre AS categoria, p.nombre AS producto, p.precio, p.stock
FROM categoria c
LEFT JOIN producto p ON p.categoria = c.nombre
ORDER BY c.nombre, p.nombre;

-- Cuántos productos tiene cada categoría
SELECT c.nombre, COUNT(p.id) AS cantidad_productos
FROM categoria c
LEFT JOIN producto p ON p.categoria = c.nombre
GROUP BY c.nombre;
```

**Verlo en el sitio:** http://localhost:5173/categorias muestra cada categoría con sus productos, y el panel **/admin/categorias** muestra la tabla "Categoría | Productos | Acciones".

---

**¿Por qué por nombre y no con `@ManyToOne`?**

| | Por nombre (lo que usa el proyecto) | Con `@ManyToOne Categoria` |
|---|---|---|
| JSON del producto | `"categoria": "Frutas Frescas"`, lo que el frontend usa directo para filtrar y mostrar | `"categoria": {"id": 1, "nombre": "..."}` o un `categoriaId` que hay que traducir |
| Renombrar una categoría | Hay que actualizar los productos (`renombrarCategoria`) | Automático (solo cambia la fila de `categoria`) |
| Integridad | La garantiza el service | La garantiza MySQL con una clave foránea |
| Crear productos | Basta con escribir el nombre; la categoría se crea si falta | Primero hay que crear la categoría y usar su `id` |

Se eligió **por nombre** para mantener el JSON simple y compatible con el frontend, y las reglas de `CatalogoService` cubren la consistencia. Con `@ManyToOne` sería lo más "formal" en un proyecto más grande, y el cambio estaría en `Producto`, `ProductoRequest`, `CatalogoService` y en el frontend (`toCatalogProduct`).

---

### Pregunta: ¿Usas fetch o Axios? ¿Qué se ocupa para conectarse al backend?

**Respuesta:**

Se usa **`fetch`**, la función que **ya viene incluida en el navegador**. El proyecto **no usa Axios**: no está en el `package.json` del frontend ni se importa en ningún archivo.

**Dónde se usa `fetch`**

| Archivo | Para qué |
|---|---|
| **`src/js/api.js`** (función `send`) | **Todas** las llamadas al backend (`/api/...`): login, productos, categorías, pedidos, usuarios, reportes |
| `src/hooks/useFetch.js` | Solo para leer un archivo JSON estático del propio frontend (`/data/sucursales.json`, en la página "Nosotros"). **No** llama al backend |

Hay **un solo `fetch` hacia el backend** en todo el frontend, dentro de `send`:

```js
async function send(path, method, body, token) {
  const headers = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'   // avisa que se envía JSON
  if (token) headers.Authorization = `Bearer ${token}`                   // token JWT
  try {
    return await fetch(`/api${path}`, {                                   // ← fetch
      method,                                                             // GET, POST, PUT, DELETE
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),        // objeto → texto JSON
    })
  } catch {
    throw new ApiError('No se pudo conectar con el servidor. Revisa que el backend esté encendido.', 0)
  }
}

async function readResponse(response) {
  const data = response.status === 204 ? null : await response.json().catch(() => null)   // texto → objeto
  if (!response.ok) throw new ApiError(data?.error || `Error del servidor (${response.status}).`, response.status, data?.campos)
  return data
}
```

Las páginas **nunca** llaman a `fetch` directamente: usan las funciones de `api.js` (`login`, `getProductos`, `createPedido`...), que a su vez usan `send`. Así, toda la conexión está en **un solo lugar**.

**Lo que Axios haría solo y aquí se programó a mano**

`fetch` es más básico que Axios. Las funciones de `api.js` cubren lo que falta:

| Necesidad | Con Axios | En este proyecto (fetch) |
|---|---|---|
| Enviar JSON | Automático | `JSON.stringify(body)` + header `Content-Type` en `send` |
| Leer JSON | Automático (`response.data`) | `response.json()` en `readResponse` |
| Tratar 4xx/5xx como error | Automático (lanza error) | `fetch` **no** lanza error con 400/401/500; `readResponse` revisa `response.ok` y lanza `ApiError` |
| URL base (`/api`) | `axios.create({ baseURL: '/api' })` | `` fetch(`/api${path}`) `` |
| Agregar el token a cada petición | Interceptor de *request* | `request` obtiene el token y `send` agrega `Authorization: Bearer ...` |
| Renovar el token si responde 401 | Interceptor de *response* | `request` detecta el 401, llama a `refreshSession()` y repite la petición |
| Mensaje si el backend está apagado | `error.request` | `catch` en `send` → "No se pudo conectar con el servidor..." |

**¿Por qué fetch y no Axios?**

- **No hay que instalar nada**: viene en todos los navegadores modernos.
- El proyecto necesita poco: con unas 60 líneas en `api.js` se resolvieron el JSON, los errores, el token y la renovación.
- En las **pruebas** (Vitest) es fácil de simular: se reemplaza `fetch` con `vi.fn()` (por ejemplo, en `src/test/sesion-jwt.test.jsx` y `stock-critico.test.jsx`).

Si se quisiera cambiar a Axios, **solo habría que modificar `send` y `readResponse` en `api.js`**; las páginas no cambiarían, porque ninguna usa `fetch` directamente.

**Cómo comprobarlo**

- En el frontend, `package.json` no tiene `axios` en `dependencies`.
- Buscar en el código: `fetch(` aparece solo en `src/js/api.js` y `src/hooks/useFetch.js`; `axios` no aparece.
- En el navegador: **F12 → Red** (*Network*) → las peticiones a `/api/...` aparecen con tipo **fetch**.

---

### Pregunta: ¿Cómo sacarías el token aquí (en el `fetch` del frontend)?

**Respuesta:**

El token **no se escribe en cada `fetch`**: se **guarda una vez** al iniciar sesión y después **se saca de `localStorage`** antes de cada petición protegida. El recorrido completo es:

```
1. Login       → el backend responde {token, refreshToken, ...}
2. Guardar     → api.js (saveAuth) lo guarda en localStorage["sesion_activa"]
3. Sacar       → api.js (currentToken) lo lee con getSession().token
4. Enviar      → api.js (send) lo pone en el header Authorization: Bearer <token>
5. Backend     → JwtFilter lo saca del header con authHeader.substring(7)
```

---

**Paso 1 y 2 — De dónde sale y dónde se guarda (`api.js` → `login` / `saveAuth`)**

```js
export async function login(username, password) {
  return saveAuth(await request('/auth/login', { method: 'POST', body: { username, password } }))
}

function saveAuth(data) {
  // data = respuesta del backend: { token, refreshToken, rol, usuario, ... }
  const session = { ...toSessionUser(data.usuario), token: data.token, refreshToken: data.refreshToken }
  setSession(session)          // lo guarda en localStorage
  return session
}
```

`setSession` y `getSession` están en `src/js/storage.js`:
```js
export function getSession() {
  return readStorage('sesion_activa', null)      // lee y convierte el JSON guardado
}

export function setSession(user) {
  writeStorage('sesion_activa', user)            // guarda como JSON
  window.dispatchEvent(new Event('hh:session-change'))
}
```

En `localStorage` queda así:
```json
sesion_activa = {
  "id": 1,
  "username": "admin",
  "nombre": "Administrador HuertoHogar",
  "rol": "admin",
  "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbiIs...",
  "refreshToken": "eyJhbGciOiJIUzI1NiJ9..."
}
```

**Paso 3 — Sacar el token (`api.js` → `currentToken`)**

```js
async function currentToken() {
  const session = getSession()                     // lee localStorage["sesion_activa"]
  if (!session?.token) return null                 // sin sesión → sin token
  if (!isExpiringSoon(session.token)) return session.token   // ← aquí se saca el token
  return (await refreshSession())?.token ?? null   // si vence en < 30 s, pide uno nuevo
}
```

La forma más corta de sacarlo en cualquier archivo del frontend es:
```js
import { getSession } from './storage.js'

const token = getSession()?.token
```

`currentToken` agrega una mejora: **lee la fecha de vencimiento** dentro del token y, si le quedan menos de 30 segundos, lo renueva antes de usarlo:
```js
export function tokenExpiresAt(token) {
  try {
    // El token es "encabezado.contenido.firma": se toma la parte del medio (Base64) y se lee "exp".
    const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')))
    return typeof payload.exp === 'number' ? payload.exp * 1000 : null
  } catch {
    return null
  }
}
```

**Paso 4 — Ponerlo en el `fetch` (`api.js` → `request` y `send`)**

```js
async function request(path, { method = 'GET', body, auth = false } = {}) {
  if (!auth) return readResponse(await send(path, method, body, null))   // pública: sin token

  let token = await currentToken()                 // ← saca el token
  ...
  let response = await send(path, method, body, token)
  ...
}

async function send(path, method, body, token) {
  const headers = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (token) headers.Authorization = `Bearer ${token}`        // ← lo agrega al header
  return await fetch(`/api${path}`, { method, headers, body: ... })
}
```

Cada función decide si necesita token con `auth`:
```js
export function getProductos() {
  return request('/productos')                                       // pública, sin token
}
export function createProducto(producto) {
  return request('/productos', { method: 'POST', body: producto, auth: true })   // con token
}
```

**Paso 5 — El backend lo saca del header (`JwtFilter.java`)**

```java
String authHeader = request.getHeader("Authorization");   // "Bearer eyJhbGci..."
if (authHeader != null && authHeader.startsWith("Bearer ") ...) {
    Claims claims = jwtService.parse(authHeader.substring(7));   // quita "Bearer " (7 caracteres) → el token
    String rol = claims.get("rol", String.class);                // saca el rol de adentro
    ...
}
```

---

**Cómo sacar el token a mano (para probar en Swagger o Postman)**

**Opción A — Desde el navegador (con sesión iniciada en la tienda)**

1. Abrir http://localhost:5173 e iniciar sesión.
2. **F12** → pestaña **Aplicación** (*Application*) → **Almacenamiento local** (*Local Storage*) → `http://localhost:5173`.
3. Hacer clic en la clave **`sesion_activa`** y copiar el valor de **`token`**.

O en la pestaña **Consola** (*Console*):
```js
JSON.parse(localStorage.getItem('sesion_activa')).token
```
Imprime el token, listo para copiar.

**Opción B — Desde la pestaña Red**

**F12** → **Red** (*Network*) → hacer clic en una petición protegida (por ejemplo `usuarios` en `/admin/usuarios`) → **Encabezados** (*Headers*) → **Encabezados de solicitud** → `Authorization: Bearer eyJhbGci...`. El token es lo que va después de `Bearer `.

**Opción C — Desde Swagger**

`POST /api/auth/login` con `{"username":"admin","password":"admin123"}` → copiar el campo **`token`** de la respuesta (sección "Hacer una operación CRUD en Swagger").

**Opción D — Desde la terminal (PowerShell)**

```powershell
$r = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login `
     -ContentType 'application/json' -Body '{"username":"admin","password":"admin123"}'
$r.token
```
Y para usarlo:
```powershell
Invoke-RestMethod -Uri http://localhost:8080/api/usuarios -Headers @{ Authorization = "Bearer $($r.token)" }
```

---

**Ver qué hay dentro del token**

Pegar el token en **https://jwt.io**, o en la consola del navegador:
```js
JSON.parse(atob(JSON.parse(localStorage.getItem('sesion_activa')).token.split('.')[1]))
```
Resultado:
```json
{ "sub": "admin", "tipo": "access", "iat": 1795524554, "exp": 1795528154, "rol": "ADMIN" }
```

> **Cuidado:** el token da acceso a la cuenta mientras no venza (24 horas). Se puede copiar para pruebas locales, pero no se debe compartir ni subir a GitHub.

**Archivos que participan**

| Archivo | Qué hace con el token |
|---|---|
| Frontend `src/js/api.js` → `login`, `saveAuth` | Lo recibe del backend y lo guarda |
| Frontend `src/js/storage.js` → `setSession`, `getSession` | Lo escribe y lo lee en `localStorage["sesion_activa"]` |
| Frontend `src/js/api.js` → `currentToken`, `tokenExpiresAt`, `refreshSession` | Lo saca, revisa si está por vencer y lo renueva |
| Frontend `src/js/api.js` → `request`, `send` | Lo pone en el header `Authorization: Bearer ...` del `fetch` |
| Backend `security/JwtFilter.java` | Lo saca del header con `substring(7)` y lo valida |
| Backend `controller/AuthController.java` | Lo crea en `/login` y `/refresh` |

---

### Pregunta: ¿Cómo se crea una compra desde Swagger?

**Respuesta:**

Una compra es un **pedido**, y se crea con **`POST /api/pedidos`**. Es un endpoint **público**: se puede comprar sin cuenta. Si se autoriza con el token de un cliente, el pedido queda **asociado a su cuenta** y aparece en "Mis pedidos".

Lo importante: **solo se envían el id del producto y la cantidad**. El backend (`PedidoService`) pone el precio desde la base de datos, aplica el descuento, calcula el IVA (19 %) y el despacho ($2.990, gratis desde $25.000 de neto), descuenta el stock y genera el código `HH-NNNNN`.

**Paso 1 — Ver el id y el stock de un producto**

1. Grupo **Productos** → **`GET /api/productos`** → **Try it out** → **Execute**.
2. Anotar el **`id`** y el **`stock`** del producto que se va a comprar. Ejemplo: Manzanas Fuji → `"id": 1`, `"precio": 1200`, `"descuento": 10`, `"stock": 32`.

**Paso 2 — Iniciar sesión como cliente (opcional, recomendado)**

1. **`POST /api/auth/login`** con:
   ```json
   { "username": "cliente@gmail.com", "password": "cliente123" }
   ```
2. Copiar el **`token`** → **Authorize** → pegarlo (sin "Bearer ") → **Authorize** → **Close**.

Si se omite este paso, la compra se registra **sin cuenta** (`usuarioId: null`).

**Paso 3 — Crear la compra**

1. Grupo **Pedidos** → **`POST /api/pedidos`** → **Try it out**.
2. **Request body**:
   ```json
   {
     "items": [
       { "productoId": 1, "cantidad": 2 }
     ],
     "nombre": "Juan",
     "apellidos": "Pérez",
     "correo": "cliente@gmail.com",
     "calle": "Av. Las Flores 123",
     "departamento": "",
     "region": "Región Metropolitana de Santiago",
     "comuna": "Santiago",
     "indicaciones": "Dejar en conserjería",
     "fechaEntrega": "2026-12-15"
   }
   ```
   | Campo | ¿Obligatorio? | Detalle |
   |---|---|---|
   | `items` | **Sí** | Lista de `{productoId, cantidad}`; al menos uno. Cantidad de 1 a 100 |
   | `nombre`, `apellidos`, `correo` | **Sí** | Datos del cliente |
   | `calle`, `region`, `comuna` | **Sí** | Dirección de despacho |
   | `departamento`, `indicaciones`, `fechaEntrega` | No | Pueden ir vacíos |

   Para comprar varios productos se agregan más elementos a `items`, por ejemplo `[{ "productoId": 1, "cantidad": 2 }, { "productoId": 7, "cantidad": 1 }]`.
3. **Execute**. Respuesta **201 Created**:
   ```json
   {
     "id": 5,
     "codigo": "HH-48213",
     "estado": 1,
     "estadoNombre": "Confirmado",
     "usuarioId": 2,
     "clienteNombre": "Juan Pérez",
     "items": [
       { "productoId": 1, "nombre": "Manzanas Fuji", "precioOriginal": 1200, "precioUnitario": 1080, "cantidad": 2, "subtotal": 2160 }
     ],
     "subtotal": 2160,
     "iva": 410,
     "despacho": 2990,
     "total": 5560,
     "...": "..."
   }
   ```
   - `precioUnitario` 1080 = $1.200 con 10 % de descuento.
   - `iva` 410 = 19 % de 2160 (redondeado). `despacho` 2990 porque el neto es menor que $25.000.
   - Anotar el **`codigo`** (en el ejemplo `HH-48213`; cada compra recibe uno distinto).

**Paso 4 — Comprobar el resultado**

| Comprobación | Dónde | Resultado esperado |
|---|---|---|
| El stock bajó | `GET /api/productos/1` | `"stock"` bajó en 2 (de 32 a 30) |
| La boleta | `GET /api/pedidos/boleta/{codigo}` (con el token del cliente) | 200 con los productos y montos |
| Mis pedidos | `GET /api/pedidos/mis-pedidos` (con el token del cliente) | El pedido nuevo aparece primero |
| El seguimiento | `GET /api/pedidos/seguimiento/{codigo}` (público) | `"estadoNombre": "Confirmado"` |
| En la web | http://localhost:5173/seguimiento → escribir el código → **Rastrear** | Etapa 1 "Confirmado" marcada |
| En el panel | `/admin/ordenes` (como admin) | El pedido aparece en la lista y se puede ver su boleta |

**Si algo falla**

| Respuesta | Causa | Solución |
|---|---|---|
| **409** `"Stock insuficiente para Manzanas Fuji: quedan N."` | Se pidió más de lo que hay | Pedir una cantidad menor o igual al stock. No se guarda nada ni se descuenta stock |
| **404** `"Uno de los productos del carrito ya no existe."` | El `productoId` no existe | Revisar el id con `GET /api/productos` |
| **400** con `"campos"` | Falta un dato obligatorio, el correo no es válido o la cantidad es 0 o mayor que 100 | Corregir según el mensaje |
| **400** `"El formato de los datos enviados no es válido."` | JSON mal escrito | Revisar comas y comillas |
| `usuarioId` es `null` | No se hizo **Authorize** | Es una compra sin cuenta; para asociarla, hacer el Paso 2 |

**¿Qué pasa por dentro?**

```
POST /api/pedidos  {items: [{productoId: 1, cantidad: 2}], ...}
   → PedidoController.crear(@Valid PedidoRequest)          ← valida los campos (400)
   → PedidoService.crear(datos, usuario del token o null)  ← @Transactional: todo o nada
        por cada producto: findByIdParaActualizar (bloquea la fila)
                           ¿cantidad > stock? → 409
                           stock = stock - cantidad
                           precio con descuento desde la BD
        IVA 19 %, despacho, total, código HH-NNNNN
        INSERT pedido + detalle_pedido (MySQL)
   ← 201 PedidoResponse
```

---

### Pregunta: ¿Dónde se crea el JSON Web Token (JWT)?

**Respuesta:**

El token se **crea** en **`security/JwtService.java`**, en el método **`construir`**. Se **pide** desde **`controller/AuthController.java`**, en el método **`emitirTokens`**, cada vez que alguien inicia sesión (`POST /api/auth/login`) o renueva el token (`POST /api/auth/refresh`).

```
POST /api/auth/login {username, password}
   → AuthController.login()           comprueba la contraseña con AuthenticationManager (BCrypt)
   → AuthController.emitirTokens()     pide los dos tokens
       → JwtService.generateToken(username, rol)       token de ACCESO (24 h, con el rol)
       → JwtService.generateRefreshToken(username)     token de RENOVACIÓN (7 días, sin rol)
           → JwtService.construir(...)                 ← AQUÍ SE CREA Y SE FIRMA EL JWT
   ← {token, refreshToken, rol, usuario, ...}
```

**1. La clave con la que se firma: el constructor de `JwtService`**

```java
public JwtService(@Value("${jwt.secret}") String secret,                       // lee la clave de application.yml
                  @Value("${jwt.expiration-ms}") long expirationMs,            // 24 horas
                  @Value("${jwt.refresh-expiration-ms}") long refreshExpirationMs) { // 7 días
    this.secretKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));       // texto Base64 → clave HMAC-SHA256
    ...
}
```

**2. Dónde se arma y se firma: `JwtService.construir`**

```java
private String construir(String username, String tipo, long duracionMs, String rol) {
    Date ahora = new Date();
    var builder = Jwts.builder()                              // empieza a construir el token
            .subject(username)                                // "sub": dueño del token (ej. "admin")
            .claim("tipo", tipo)                              // "tipo": "access" o "refresh"
            .issuedAt(ahora)                                  // "iat": cuándo se creó
            .expiration(new Date(ahora.getTime() + duracionMs)); // "exp": cuándo vence
    if (rol != null) builder.claim("rol", rol);               // "rol": solo en el token de acceso
    return builder.signWith(secretKey).compact();             // FIRMA con HS256 y lo convierte en texto
}
```

- `Jwts.builder()` es de la librería **JJWT 0.12.6** (en el `pom.xml`).
- `.signWith(secretKey)` calcula la **firma** con la clave secreta. Si alguien modifica el token, la firma deja de coincidir.
- `.compact()` produce el texto final: `encabezado.contenido.firma` (`eyJhbGciOi...`).

**3. Los dos métodos que lo usan**

```java
public String generateToken(String username, String rol) {            // token de acceso
    return construir(username, TIPO_ACCESS, expirationMs, rol);
}

public String generateRefreshToken(String username) {                  // token de renovación
    return construir(username, TIPO_REFRESH, refreshExpirationMs, null);
}
```

**4. Quién los pide: `AuthController.emitirTokens`**

```java
private AuthResponse emitirTokens(Usuario usuario) {
    String rol = usuario.getRol().name();                               // "ADMIN" o "USER", desde MySQL
    return new AuthResponse(
            jwtService.generateToken(usuario.getUsername(), rol),       // ← crea el token de acceso
            jwtService.generateRefreshToken(usuario.getUsername()),     // ← crea el de renovación
            "Bearer", jwtService.getExpirationSeconds(), usuario.getUsername(), rol, UsuarioResponse.de(usuario));
}
```

Lo llaman `login()` (después de comprobar usuario y contraseña) y `refresh()` (después de validar el token de renovación).

**El token que se obtiene** (contenido visible en https://jwt.io):
```json
{ "sub": "admin", "tipo": "access", "iat": 1796140800, "exp": 1796227200, "rol": "ADMIN" }
```

**Dónde se valida después** (no se crea, solo se lee): `JwtService.parse()` comprueba la firma y el vencimiento, y lo usa `JwtFilter` en cada petición.

| Archivo | Papel |
|---|---|
| `application.yml` (`jwt.secret`, `jwt.expiration-ms`, `jwt.refresh-expiration-ms`) | Clave y duraciones |
| `security/JwtService.java` → `construir` | **Crea y firma** el token |
| `security/JwtService.java` → `generateToken`, `generateRefreshToken` | Piden un token de acceso o de renovación |
| `controller/AuthController.java` → `emitirTokens` | Pide los tokens en el login y en el refresh |
| `security/JwtService.java` → `parse` + `security/JwtFilter.java` | Lo validan en cada petición |

---

### Pregunta: ¿Dónde está la característica que impide iniciar sesión donde no corresponde?

**Respuesta:**

Hay tres controles, y cada uno impide una cosa distinta:

| # | Qué impide | Dónde |
|---|---|---|
| 1 | **Entrar con un usuario o una contraseña incorrectos** | Backend: `AuthController.login` + `SecurityConfig.authenticationManager` + `CustomUserDetailsService` |
| 2 | **Que un cliente entre al panel de administración** | Frontend: `LoginPage` (cada rol va a su vista) y `ProtectedAdmin` en `App.jsx`. Backend: `SecurityConfig` responde 403 |
| 3 | **Enviar el formulario de login con datos mal escritos** | Frontend: `loginSchema` en `src/js/validation.js` |

---

**1. Backend: solo inicia sesión quien tiene usuario y contraseña correctos**

`controller/AuthController.java`, método `login`:
```java
private static final String CREDENCIALES_INVALIDAS = "Usuario o contraseña incorrectos.";

public AuthResponse login(@Valid @RequestBody LoginRequest datos) {
    Authentication auth;
    try {
        auth = authenticationManager.authenticate(                       // ← comprueba usuario y contraseña
                new UsernamePasswordAuthenticationToken(datos.username().trim(), datos.password()));
    } catch (AuthenticationException e) {                                 // usuario inexistente o clave mala
        throw new ApiException(HttpStatus.UNAUTHORIZED, CREDENCIALES_INVALIDAS);   // → 401, sin token
    }
    ...
    return emitirTokens(usuario);                                         // solo aquí se entrega el token
}
```

`security/SecurityConfig.java`, el `AuthenticationManager` que hace la comprobación:
```java
@Bean
public AuthenticationManager authenticationManager() {
    DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
    authProvider.setUserDetailsService(userDetailsService);   // busca al usuario en MySQL
    authProvider.setPasswordEncoder(passwordEncoder());       // compara la contraseña con BCrypt
    return new ProviderManager(authProvider);
}
```

`security/CustomUserDetailsService.java` busca al usuario por usuario o correo; si no existe, lanza `UsernameNotFoundException`.

Puntos clave:
- **Sin contraseña correcta no hay token**, y sin token no se puede usar ningún endpoint protegido (401).
- La contraseña se compara contra el **hash BCrypt**; la contraseña real nunca se guarda.
- **El mismo mensaje y el mismo 401** si el usuario no existe o si la contraseña es incorrecta: así no se puede adivinar qué usuarios existen. Lo comprueba la prueba `loginRespondeIgualSiElUsuarioNoExisteOSiLaClaveEsIncorrecta`.
- El **rol** del token sale de la base de datos, no de lo que envía el usuario: nadie puede iniciar sesión "como admin" si su cuenta es de cliente.

**2. Cada rol entra solo a su parte del sitio**

Frontend, `src/pages/LoginPage.jsx`: después del login, el rol que devolvió el backend decide a dónde va:
```js
const session = await login(email.trim(), password)    // POST /api/auth/login
onNavigate(session.rol === 'admin' ? '/admin' : '/')   // ADMIN → panel; cliente → tienda
```

Frontend, `src/App.jsx` → `ProtectedAdmin`: si un cliente escribe `/admin` en la URL, se le pregunta el rol al backend (`GET /api/auth/me`) y se muestra la pantalla **"Acceso restringido"** (ver la pregunta "Que el usuario no entre como admin por la URL").

Backend, `security/SecurityConfig.java`: aunque alguien se salte el frontend, los endpoints del panel tienen `hasRole("ADMIN")` y responden **403** a un token de cliente.

**3. Frontend: el formulario no se envía con datos inválidos**

`src/js/validation.js` → `loginSchema` (Yup + React Hook Form):
```js
export const loginSchema = yup.object({
  email: yup.string().trim().required('Ingresa tu correo o usuario.')
    .test('correo-o-usuario', 'Ingresa un correo @gmail.com o @hotmail.com, o tu usuario.', ...),
  password: yup.string().required('La contraseña es obligatoria.').min(8, ...),
})
```
Si los campos están vacíos o mal escritos, el mensaje aparece bajo el campo y **no se llama al backend**. Es solo comodidad: la seguridad real es el punto 1.

---

**Cómo probarlo**

| Prueba | Resultado |
|---|---|
| Login con `admin` / `clavemala1` | 401 "Usuario o contraseña incorrectos." (en la web, el mensaje en rojo) |
| Login con `noexiste@gmail.com` / `cualquiera1` | El mismo 401 y el mismo mensaje |
| Login con `cliente@gmail.com` / `cliente123` | Entra a la tienda (`/`), no al panel |
| Ese cliente escribe `/admin` | Pantalla "Acceso restringido" |
| En Swagger, con el token del cliente, `GET /api/usuarios` | 403 |

---

### Pregunta: ¿Cómo se conecta el proyecto a la base de datos?

**Respuesta:**

El backend se conecta a **MySQL 8.4**, que corre en un contenedor de **Docker**. Solo el **backend** habla con la base de datos; el frontend nunca se conecta a MySQL, solo llama a la API REST.

```
Frontend ──fetch /api──▶ Backend (Spring Boot)
                           Controller → Service → Repository (JPA)
                                                     │ Hibernate genera el SQL
                                                     │ driver JDBC (mysql-connector-j)
                                                     ▼
                              localhost:3306 ──▶ contenedor huertohogar-mysql (Docker)
                                                 base de datos: huertohogar
```

Intervienen **cinco piezas**:

**1. `docker-compose.yml`: crea la base de datos**

```yaml
services:
  mysql:
    image: mysql:8.4                    # MySQL 8.4
    container_name: huertohogar-mysql
    environment:
      MYSQL_DATABASE: huertohogar       # base que se crea al iniciar
      MYSQL_USER: huerto                # usuario que usa el backend
      MYSQL_PASSWORD: huerto123
    ports:
      - "3306:3306"                     # MySQL queda disponible en localhost:3306
    volumes:
      - mysql_data:/var/lib/mysql       # los datos se guardan aunque se detenga el contenedor
```
Se levanta con `docker compose up -d`.

**2. `pom.xml`: las librerías**

| Dependencia | Para qué |
|---|---|
| `spring-boot-starter-data-jpa` | JPA + Hibernate: convierte objetos Java en filas y genera el SQL |
| `mysql-connector-j` | Driver JDBC: el "cable" entre Java y MySQL |

**3. `src/main/resources/application.yml`: los datos de conexión**

```yaml
spring:
  datasource:
    url: ${DB_URL:jdbc:mysql://localhost:3306/huertohogar?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Santiago}
    username: ${DB_USER:huerto}
    password: ${DB_PASSWORD:huerto123}
    driver-class-name: com.mysql.cj.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: update
```

| Parte | Significado |
|---|---|
| `jdbc:mysql://` | Protocolo: JDBC con MySQL |
| `localhost:3306` | Dónde está MySQL (el puerto que expone Docker) |
| `/huertohogar` | Nombre de la base de datos |
| `useSSL=false&allowPublicKeyRetrieval=true` | Permite conectarse a un MySQL local sin certificados |
| `serverTimezone=America/Santiago` | Zona horaria de Chile |
| `username` / `password` | Los mismos de `docker-compose.yml` |
| `ddl-auto: update` | Hibernate **crea o actualiza las tablas solo**, a partir de las entidades, sin borrar datos |

Con estos datos, Spring Boot crea automáticamente el **pool de conexiones** (HikariCP) al arrancar. Si MySQL no está corriendo, el backend no arranca y muestra `Communications link failure`.

**4. `model/`: las entidades (las tablas)**

```java
@Entity                                                   // esta clase es una tabla
public class Producto {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                                      // columna id (AUTO_INCREMENT)
    @Column(nullable = false)
    private String nombre;                                // columna nombre NOT NULL
    ...
}
```
Por cada `@Entity` (`Usuario`, `Producto`, `Categoria`, `Pedido`, `DetallePedido`) Hibernate crea una tabla. Ver el diagrama entidad-relación en la sección 6.2.

**5. `repository/`: las consultas**

```java
public interface ProductoRepository extends JpaRepository<Producto, Long> {
    List<Producto> findByCategoriaIgnoreCase(String categoria);   // SQL generado desde el nombre
}
```
Spring Data crea la implementación automáticamente: `findAll()`, `save()`, `delete()`... se convierten en `SELECT`, `INSERT`, `UPDATE` y `DELETE`. **No se escribe SQL a mano** (salvo un par de `@Query`).

---

**Ejemplo: qué pasa al crear un producto**

```
POST /api/productos  →  ProductoController.crear()
                     →  CatalogoService.crearProducto()      (@Transactional)
                     →  productoRepository.save(producto)
                     →  Hibernate: INSERT INTO producto (nombre, precio, ...) VALUES (...)
                     →  JDBC → localhost:3306 → MySQL en Docker
```

**Cómo comprobar la conexión**

1. `docker ps` → aparece `huertohogar-mysql` con estado `healthy`.
2. Al arrancar el backend (`mvn spring-boot:run`) aparecen `HikariPool-1 - Start completed` y `Started DemoApplication`.
3. Crear un producto en Swagger y verlo en la base (por ejemplo con DBeaver o con `docker exec -it huertohogar-mysql mysql -uhuerto -phuerto123 huertohogar`).

**Pruebas automáticas:** `src/test/resources/application.yml` cambia la conexión por **H2 en memoria**, así `mvn test` no necesita Docker.
