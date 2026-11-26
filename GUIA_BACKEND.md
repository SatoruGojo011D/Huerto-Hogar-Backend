# Guía del Backend de HuertoHogar

Esta guía explica qué hace el backend de HuertoHogar, cómo está organizado y para qué sirve cada archivo.

---

## 1. ¿Qué es este backend?

Es una **API REST** hecha con **Spring Boot 3**. La usa el frontend de React (HuertoHogar) para:

1. **Iniciar sesión** y entregar un **token JWT** que incluye el **rol** del usuario (`ADMIN` o `USER`).
2. **Administrar el catálogo de productos** (listar, ver, crear, editar y eliminar).
3. **Guardar los datos en MySQL**, que corre dentro de un contenedor de **Docker**.

Reglas de acceso:

| Acción | ¿Necesita token? |
|---|---|
| Iniciar sesión (`POST /api/auth/login`) | No |
| Ver productos (`GET /api/productos...`) | No: el catálogo es público |
| Ver a quién pertenece un token (`GET /api/auth/me`) | Sí: token de **cualquier rol** |
| Crear, editar o eliminar productos | Sí: token de rol **ADMIN** |

---

## 2. Tecnologías

| Tecnología | Versión | Para qué se usa |
|---|---|---|
| Java | 17 | Lenguaje del proyecto |
| Spring Boot | 3.3.5 | Framework base: servidor web, configuración automática |
| Spring Web | (de Spring Boot) | Crear los endpoints REST (`@RestController`) |
| Spring Data JPA + Hibernate | (de Spring Boot) | Guardar y leer objetos Java en la base de datos sin escribir SQL |
| Spring Security 6 | (de Spring Boot) | Proteger los endpoints y validar quién hace cada petición |
| JJWT | 0.12.6 | Crear y validar los tokens JWT |
| BCrypt | (de Spring Security) | Cifrar las contraseñas |
| springdoc-openapi (Swagger UI) | 2.6.0 | Página web para ver y probar todos los endpoints |
| MySQL | 8.4 | Base de datos |
| Docker Compose | — | Levantar MySQL en un contenedor |
| Maven | — | Descargar dependencias, compilar y ejecutar |

---

## 3. Estructura de carpetas

```
Huerto-Hogar-Backend/
├── pom.xml                         → Dependencias y configuración de Maven
├── docker-compose.yml              → Contenedor de MySQL
├── .gitignore                      → Archivos que no se suben a Git
├── GUIA_BACKEND.md                 → Esta guía
└── src/main/
    ├── resources/
    │   └── application.yml         → Configuración: conexión a MySQL, JPA
    └── java/com/example/demo/
        ├── DemoApplication.java    → Punto de entrada (main)
        ├── model/                  → Entidades: las tablas de la base de datos
        │   ├── Usuario.java
        │   ├── Rol.java
        │   └── Producto.java
        ├── repository/             → Acceso a la base de datos
        │   ├── UsuarioRepository.java
        │   └── ProductoRepository.java
        ├── controller/             → Endpoints REST (lo que llama el frontend)
        │   ├── AuthController.java
        │   └── ProductoController.java
        ├── security/               → Seguridad y JWT
        │   ├── JwtService.java
        │   ├── JwtFilter.java
        │   ├── CustomUserDetailsService.java
        │   └── SecurityConfig.java
        └── config/                 → Datos iniciales y configuración de Swagger
            ├── DataInitializer.java
            ├── ProductoInitializer.java
            └── OpenApiConfig.java
```

El proyecto sigue la arquitectura en capas típica de Spring:

```
  Frontend (React)
        │  petición HTTP (JSON)
        ▼
  ┌──────────────┐
  │  security/   │  ← revisa el token antes de dejar pasar la petición
  └──────┬───────┘
         ▼
  ┌──────────────┐
  │ controller/  │  ← recibe la petición y decide qué hacer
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
```

---

## 4. Cómo ejecutarlo

**Requisitos:** Java 17 o superior, Maven y Docker Desktop.

1. Abrir **Docker Desktop**.
2. En la carpeta del backend, levantar MySQL:
   ```bash
   docker compose up -d
   ```
3. Ejecutar el backend (desde IntelliJ con `DemoApplication`, o en la terminal):
   ```bash
   mvn spring-boot:run
   ```
4. El backend queda en **http://localhost:8080**. En la consola aparece:
   ```
   ====== USUARIOS CREADOS: admin / admin123 (ADMIN) y usuario / usuario123 (USER) ======
   ```

**Usuarios de prueba:**

| Usuario | Contraseña | Rol | Qué puede hacer |
|---|---|---|---|
| `admin` | `admin123` | `ADMIN` | Todo: ver, crear, editar y eliminar productos |
| `usuario` | `usuario123` | `USER` | Ver productos y usar `/api/auth/me`; **no** puede administrar productos |

**Swagger (probar la API desde el navegador):** http://localhost:8080/swagger-ui.html (ver la sección 11).

Comandos útiles de Docker:

| Comando | Qué hace |
|---|---|
| `docker compose up -d` | Levanta MySQL en segundo plano |
| `docker compose down` | Detiene MySQL **conservando** los datos |
| `docker compose down -v` | Detiene MySQL y **borra** todos los datos |
| `docker ps` | Muestra los contenedores que están corriendo |

---

## 5. Archivos de configuración

### 5.1 `pom.xml`

Es el archivo de **Maven**. Define el proyecto y sus **dependencias** (las librerías que se descargan):

- **`spring-boot-starter-parent` 3.3.5**: hereda versiones compatibles de todas las librerías de Spring.
- **`spring-boot-starter-web`**: servidor web Tomcat integrado y soporte para crear APIs REST que responden JSON.
- **`spring-boot-starter-data-jpa`**: JPA/Hibernate para trabajar con la base de datos usando clases Java.
- **`spring-boot-starter-security`**: Spring Security, que protege los endpoints.
- **`mysql-connector-j`**: el driver que permite a Java conectarse a MySQL.
- **`jjwt-api`, `jjwt-impl`, `jjwt-jackson` 0.12.6**: las tres partes de la librería JWT (la interfaz, la implementación y la conversión a JSON).
- **`springdoc-openapi-starter-webmvc-ui` 2.6.0**: genera automáticamente la documentación de la API y la página de **Swagger UI**.
- **`spring-boot-maven-plugin`**: permite ejecutar el proyecto con `mvn spring-boot:run`.

También fija **Java 17** (`<java.version>17</java.version>`).

### 5.2 `src/main/resources/application.yml`

Configuración de Spring Boot:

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
    open-in-view: false
```

- **`datasource`**: datos de conexión a MySQL.
  - La sintaxis `${DB_URL:valor}` significa: "usa la variable de entorno `DB_URL` si existe; si no, usa el valor por defecto". Así se puede cambiar la conexión sin tocar el código.
  - `useSSL=false` y `allowPublicKeyRetrieval=true` permiten conectarse a MySQL local sin certificados.
  - `serverTimezone=America/Santiago` fija la zona horaria de Chile.
- **`ddl-auto: update`**: Hibernate **crea o actualiza las tablas automáticamente** a partir de las clases de `model/`. Por eso no hay que escribir `CREATE TABLE`.
- **`open-in-view: false`**: cierra la conexión a la base de datos al terminar cada consulta (buena práctica; evita una advertencia de Spring).
- El servidor usa el puerto **8080** por defecto.

### 5.3 `docker-compose.yml`

Levanta **MySQL 8.4** en un contenedor llamado `huertohogar-mysql`:

| Configuración | Valor | Significado |
|---|---|---|
| `MYSQL_DATABASE` | `huertohogar` | Base de datos que se crea al iniciar |
| `MYSQL_USER` / `MYSQL_PASSWORD` | `huerto` / `huerto123` | Usuario que usa el backend |
| `MYSQL_ROOT_PASSWORD` | `root` | Contraseña del superusuario de MySQL |
| `ports: "3306:3306"` | — | Expone MySQL en `localhost:3306` |
| `volumes: mysql_data` | — | Guarda los datos fuera del contenedor, así no se pierden al detenerlo |
| `healthcheck` | `mysqladmin ping` | Docker revisa cada 5 segundos que MySQL esté respondiendo |
| `restart: unless-stopped` | — | Si Docker se reinicia, MySQL vuelve a levantarse solo |

Para ver las tablas con un cliente (MySQL Workbench, IntelliJ, DBeaver): host `localhost`, puerto `3306`, usuario `huerto`, contraseña `huerto123`, base `huertohogar`.

### 5.4 `.gitignore`

Evita subir a Git archivos generados o personales: `target/` (código compilado), `.idea/` y `*.iml` (IntelliJ), `.vscode/` (VS Code).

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

- Es la clase que se ejecuta para iniciar todo.
- **`@SpringBootApplication`** activa la configuración automática y hace que Spring **busque todas las clases** marcadas con `@Component`, `@Service`, `@RestController`, `@Configuration`, etc. dentro del paquete `com.example.demo` y las cree automáticamente (a estos objetos se les llama **beans**).

---

### 6.2 Carpeta `model/` — Entidades

Una **entidad** es una clase Java que representa una **tabla** de la base de datos. Cada objeto es una **fila**.

#### `Usuario.java`

Tabla `usuario`. Guarda los usuarios que pueden iniciar sesión.

| Campo | Tipo | Detalle |
|---|---|---|
| `id` | `Long` | Clave primaria, autoincremental |
| `username` | `String` | Único y obligatorio |
| `password` | `String` | Obligatorio, largo 100. Guarda la contraseña **cifrada con BCrypt** |
| `rol` | `Rol` | `ADMIN` o `USER`. Por defecto `USER` |

Anotaciones importantes:
- **`@Entity`**: indica que la clase es una tabla.
- **`@Id` + `@GeneratedValue(strategy = GenerationType.IDENTITY)`**: el `id` lo genera la base de datos (1, 2, 3...).
- **`@Column(unique = true, nullable = false)`**: el `username` no se puede repetir ni estar vacío.
- **`@Column(length = 100)`** en `password`: un hash BCrypt mide **60 caracteres**. Si la columna fuera más corta, el hash se cortaría y el login fallaría siempre (es uno de los errores comunes de la guía).
- **`@Enumerated(EnumType.STRING)`** en `rol`: guarda el rol como texto (`"ADMIN"`, `"USER"`) en vez de un número. Así la tabla se entiende al mirarla y no se rompe si se agrega otro rol.

#### `Rol.java`

Un **enum** (lista cerrada de valores) con los roles posibles:

```java
public enum Rol {
    ADMIN,   // administra el catálogo
    USER     // usuario normal
}
```

Usar un enum en vez de un `String` libre evita errores de escritura: no se puede guardar un rol que no exista (por ejemplo `"Admin"` o `"ADMNI"`).

#### `Producto.java`

Tabla `producto`. Cada producto del catálogo de la tienda.

| Campo | Tipo | Ejemplo | Detalle |
|---|---|---|---|
| `id` | `Long` | `1` | Clave primaria autoincremental |
| `nombre` | `String` | `Manzanas Fuji` | Obligatorio |
| `descripcion` | `String` | `Manzanas crocantes...` | Hasta 500 caracteres |
| `categoria` | `String` | `Frutas Frescas` | |
| `precio` | `Double` | `1200.0` | Obligatorio, en pesos chilenos |
| `descuento` | `Integer` | `10` | Porcentaje de descuento (0 a 90) |
| `stock` | `Integer` | `32` | Unidades disponibles |
| `unidad` | `String` | `kg`, `frasco 500 g` | Unidad de venta |
| `origen` | `String` | `Valle del Maule` | Lugar de producción |
| `practicas` | `String` | `Cultivo local...` | Prácticas sostenibles (hasta 500) |
| `impacto` | `String` | `Huella de carbono baja...` | Impacto ambiental (hasta 500) |
| `imagenUrl` | `String` | `img/manzanas-fuji.png` | Ruta de la imagen **en el frontend** |

Ambas clases tienen **getters y setters** para cada campo, que usan JPA (para leer/escribir en la base) y Jackson (para convertir el objeto a JSON y viceversa).

---

### 6.3 Carpeta `repository/` — Acceso a datos

Un **repositorio** es una interfaz que extiende `JpaRepository`. **Spring escribe la implementación automáticamente**: no hay que programar las consultas SQL.

Al extender `JpaRepository<Entidad, TipoDelId>` se obtienen gratis métodos como:

| Método | Qué hace |
|---|---|
| `findAll()` | Devuelve todas las filas |
| `findById(id)` | Busca una fila por id (devuelve un `Optional`) |
| `save(objeto)` | Inserta (si no tiene id) o actualiza (si tiene id) |
| `deleteById(id)` | Elimina por id |
| `existsById(id)` | Indica si existe |
| `count()` | Cuenta las filas |
| `deleteAll()` | Borra todas las filas |

#### `UsuarioRepository.java`

```java
Optional<Usuario> findByUsername(String username);
```

Spring lee el **nombre del método** y genera la consulta: `SELECT * FROM usuario WHERE username = ?`. Devuelve `Optional` porque el usuario puede no existir.

#### `ProductoRepository.java`

```java
List<Producto> findByCategoriaIgnoreCase(String categoria);
```

Genera: `SELECT * FROM producto WHERE UPPER(categoria) = UPPER(?)`. Sirve para filtrar productos por categoría sin importar mayúsculas.

---

### 6.4 Carpeta `security/` — Seguridad y JWT

Esta es la parte más importante. Funciona así:

```
1. LOGIN
   Frontend ──POST /api/auth/login {username, password}──▶ AuthController
                                                              │ verifica la contraseña con BCrypt
                                                              │ JwtService genera un token firmado con el rol
   Frontend ◀──── {"token": "eyJhbGci...", "rol": "ADMIN"} ───┘
   (el frontend guarda el token)

2. PETICIÓN PROTEGIDA (ej: crear producto)
   Frontend ──POST /api/productos + header "Authorization: Bearer eyJhbGci..."──▶ JwtFilter
                                                              │ extrae y valida el token
                                                              │ lee el rol guardado en el token
                                                              │ marca la petición como autenticada con ese rol
                                                              ▼
                                                        SecurityConfig revisa el rol:
                                                          ADMIN → deja pasar
                                                          USER  → 403 Forbidden
                                                              ▼
                                                        ProductoController guarda el producto
```

#### ¿Qué es un JWT?

Un **JSON Web Token** es un texto con tres partes separadas por puntos: `encabezado.contenido.firma`.

- El **contenido** (payload) guarda datos como el usuario (`sub: "admin"`), el **rol** (`rol: "ADMIN"`), la fecha de creación (`iat`) y la de vencimiento (`exp`). Ejemplo real:
  ```json
  { "sub": "usuario", "rol": "USER", "iat": 1795524554, "exp": 1795610954 }
  ```
- La **firma** se calcula con una **clave secreta** que solo conoce el servidor. Si alguien modifica el token, la firma deja de coincidir y el servidor lo rechaza.
- El servidor **no guarda sesiones**: todo lo que necesita está dentro del token. Por eso se dice que la API es **stateless** (sin estado).

#### `JwtService.java` — Crea y lee los tokens

```java
private static final SecretKey SECRET_KEY = Jwts.SIG.HS256.key().build();
private static final long EXPIRATION_TIME = 86400000; // 1 día
```

- **`SECRET_KEY`**: clave secreta para firmar con el algoritmo **HS256**. Se genera **al azar cada vez que arranca el servidor** (igual que en la guía).
  - Consecuencia: al reiniciar el backend, **todos los tokens anteriores dejan de servir** y hay que iniciar sesión otra vez.
- **`EXPIRATION_TIME`**: 86.400.000 milisegundos = **24 horas**.

Métodos:

| Método | Qué hace |
|---|---|
| `generateToken(username, rol)` | Crea un token con el usuario como `subject`, el rol como dato extra (`claim`), fecha de emisión y vencimiento, y lo firma |
| `extractUsername(token)` | Verifica la firma y devuelve el usuario guardado en el token |
| `extractRol(token)` | Verifica la firma y devuelve el rol guardado en el token (`"ADMIN"` o `"USER"`) |
| `validateToken(token, username)` | Devuelve `true` si el usuario coincide y el token no venció |
| `isTokenExpired(token)` (privado) | Compara la fecha de vencimiento con la fecha actual |
| `extractClaims(token)` (privado) | Verifica la firma y devuelve el contenido del token. Si la firma no es válida o el token venció, **lanza una excepción** |

#### `JwtFilter.java` — Revisa el token en cada petición

Extiende `OncePerRequestFilter`: se ejecuta **una vez por cada petición HTTP**, antes de llegar al controlador.

```java
protected boolean shouldNotFilter(HttpServletRequest request) {
    String path = request.getServletPath();
    return path.equals("/api/auth/login") || path.startsWith("/h2-console");
}
```

- **`shouldNotFilter`**: indica qué rutas **se saltan** el filtro. El login se salta porque en ese momento el usuario todavía no tiene token (si no, daría **error 403**, primer error común de la guía). `/h2-console` viene de la guía original y ya no se usa.

**`doFilterInternal`**, paso a paso:
1. Lee el header `Authorization`.
2. Si no existe o no empieza con `"Bearer "`, deja pasar la petición **sin autenticar** (Spring Security decidirá después si la ruta lo permite).
3. Quita `"Bearer "` (7 caracteres) para quedarse con el token.
4. Extrae el usuario del token con `JwtService`.
5. Si el token es válido, lee el rol con `jwtService.extractRol(token)`, lo convierte en una autoridad de Spring (`ROLE_ADMIN` o `ROLE_USER`), crea un `UsernamePasswordAuthenticationToken` con ella y lo guarda en el **`SecurityContextHolder`**. Desde ese momento, Spring sabe **quién** hace la petición y **qué rol** tiene.
6. Continúa con `filterChain.doFilter(...)`.

> Nota: si el token está mal formado o fue firmado con una clave anterior (por ejemplo, después de reiniciar el servidor), `extractUsername` lanza una excepción y la respuesta es **500**. El frontend lo trata como "sesión expirada" y lleva al usuario al login.

#### `CustomUserDetailsService.java` — Busca usuarios en la base

Implementa `UserDetailsService`, la interfaz que Spring Security usa para **cargar un usuario por su nombre**.

```java
public UserDetails loadUserByUsername(String username) {
    Usuario usuario = usuarioRepository.findByUsername(username)
            .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + username));
    return new User(usuario.getUsername(), usuario.getPassword(),
            List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name())));
}
```

- Busca el usuario en MySQL con `UsuarioRepository`.
- Si no existe, lanza `UsernameNotFoundException`.
- Si existe, lo convierte en un `User` de Spring Security con su usuario, contraseña cifrada y **su rol**.
- Spring Security reconoce los roles por el prefijo **`ROLE_`**: el rol `ADMIN` se entrega como `ROLE_ADMIN`. Así funciona `hasRole("ADMIN")` en `SecurityConfig`.

#### `SecurityConfig.java` — Reglas de seguridad

Clase marcada con **`@Configuration`**: sus métodos **`@Bean`** crean objetos que Spring usa en el resto de la aplicación.

**Bean `passwordEncoder()`**: devuelve un `BCryptPasswordEncoder`, que cifra contraseñas. BCrypt agrega un valor aleatorio ("sal"), así que la misma contraseña cifrada dos veces da resultados distintos; para comparar se usa `matches()`.

**Bean `authenticationManager()`**: crea el administrador de autenticación **a mano** con un `ProviderManager` y un `DaoAuthenticationProvider` (que usa `CustomUserDetailsService` + BCrypt). Se hace así para evitar el error de **dependencia circular** (`JdkDynamicAopProxy`, segundo error común de la guía).

**Bean `securityFilterChain(http)`**: la configuración principal.

| Configuración | Qué hace |
|---|---|
| `.cors(...)` | Permite que el frontend en `http://localhost:5173` llame al backend con los métodos `GET, POST, PUT, DELETE, OPTIONS` y cualquier header. Sin esto el navegador bloquearía las peticiones |
| `.csrf(csrf -> csrf.disable())` | Desactiva la protección CSRF, que sirve para sesiones con cookies. Con JWT no hace falta |
| `.requestMatchers("/api/auth/login").permitAll()` | El login es público |
| `.requestMatchers("/h2-console/**").permitAll()` | Viene de la guía (consola de H2); ya no se usa |
| `.requestMatchers("/error").permitAll()` | Permite que Spring muestre sus mensajes de error |
| `.requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()` | La página de Swagger y la documentación OpenAPI son públicas |
| `.requestMatchers(HttpMethod.GET, "/api/productos/**").permitAll()` | **Ver productos es público** (agregado para la tienda) |
| `.requestMatchers(HttpMethod.POST / PUT / DELETE, "/api/productos/**").hasRole("ADMIN")` | **Solo el rol ADMIN** puede crear, editar y eliminar productos |
| `.anyRequest().authenticated()` | Todo lo demás (por ejemplo `/api/auth/me`) requiere un token válido de **cualquier rol** |
| `.headers(... frameOptions.disable())` | Viene de la guía (para mostrar la consola de H2) |
| `.sessionManagement(STATELESS)` | No crea sesiones en el servidor: cada petición se valida solo con su token |
| `.addFilterBefore(jwtFilter, ...)` | Ejecuta `JwtFilter` **antes** del filtro de login estándar de Spring |

Spring responde **403 Forbidden** cuando una petición entra a una ruta protegida **sin token**, con un **token inválido**, o con un token cuyo **rol no tiene permiso** (por ejemplo, un `USER` que intenta crear un producto).

---

### 6.5 Carpeta `controller/` — Endpoints REST

Un **controlador** recibe las peticiones HTTP y responde con JSON.

- **`@RestController`**: la clase atiende peticiones y lo que devuelven sus métodos se convierte en JSON automáticamente.
- **`@RequestMapping("/ruta")`**: ruta base de todos los métodos de la clase.
- **`@CrossOrigin(origins = "http://localhost:5173")`**: permite peticiones desde el frontend (refuerza el CORS de `SecurityConfig`).
- **`ResponseEntity`**: permite elegir el **código HTTP** de la respuesta (200, 401, 404, etc.).

#### `AuthController.java` — Login

**`POST /api/auth/login`**

Recibe:
```json
{ "username": "admin", "password": "admin123" }
```

Pasos:
1. Busca el usuario con `userDetailsService.loadUserByUsername(username)`.
   - Si no existe → **401** `{"error": "Usuario no encontrado"}`.
   - Si ocurre otro problema (por ejemplo, la base de datos está apagada) → **500** `{"error": "Error interno: ..."}`.
2. Compara la contraseña escrita con la cifrada usando `passwordEncoder.matches(...)`.
   - Si no coincide → **401** `{"error": "Contraseña incorrecta"}`.
3. Si todo está bien, toma el rol del usuario y genera el token con `jwtService.generateToken(username, rol)` → **200**:
   ```json
   { "token": "eyJhbGciOiJIUzI1NiJ9...", "username": "admin", "rol": "ADMIN" }
   ```

**`GET /api/auth/me`** (requiere token de cualquier rol)

Devuelve a quién pertenece el token enviado. Sirve para comprobar que un token funciona y qué rol tiene:
```json
{ "username": "usuario", "rol": "USER" }
```
Recibe un parámetro `Authentication`: Spring lo llena automáticamente con los datos que `JwtFilter` guardó en el `SecurityContextHolder`.

Métodos privados:
- `rolDe(authorities)`: convierte la autoridad de Spring (`"ROLE_ADMIN"`) en el nombre del rol (`"ADMIN"`).
- `error(status, mensaje)`: arma las respuestas de error para no repetir código.

#### `ProductoController.java` — CRUD de productos

Ruta base: **`/api/productos`**. Usa `ProductoRepository` para hablar con la base de datos.

| Método HTTP | Ruta | Token | Qué hace | Respuesta |
|---|---|---|---|---|
| `GET` | `/api/productos` | No | Lista todos los productos | 200 + lista |
| `GET` | `/api/productos?categoria=Frutas Frescas` | No | Lista los productos de una categoría | 200 + lista |
| `GET` | `/api/productos/{id}` | No | Devuelve un producto | 200, o 404 si no existe |
| `POST` | `/api/productos` | **ADMIN** | Crea un producto | 200 + producto creado con su `id` |
| `PUT` | `/api/productos/{id}` | **ADMIN** | Actualiza todos los campos de un producto | 200, o 404 si no existe |
| `DELETE` | `/api/productos/{id}` | **ADMIN** | Elimina un producto | 204 sin contenido, o 404 |

Con un token de rol `USER`, los tres últimos responden **403**.

Detalles:
- **`@RequestParam(required = false) String categoria`**: el filtro por categoría es opcional.
- **`@PathVariable Long id`**: toma el `id` de la URL.
- **`@RequestBody Producto producto`**: convierte el JSON recibido en un objeto `Producto`.
- En **`crear`**, `producto.setId(null)` obliga a que la base de datos asigne un id nuevo (evita que alguien sobrescriba un producto existente enviando un `id`).
- En **`actualizar`**, busca el producto, copia campo por campo los datos nuevos y lo guarda.

---

### 6.6 Carpeta `config/` — Datos iniciales

Ambas clases implementan **`CommandLineRunner`**: su método `run()` se ejecuta **automáticamente una vez, justo después de que arranca la aplicación**.

#### `DataInitializer.java` — Usuarios de prueba

```java
usuarioRepository.deleteAll();                     // borra todos los usuarios
crearUsuario("admin", "admin123", Rol.ADMIN);
crearUsuario("usuario", "usuario123", Rol.USER);
```

- En cada arranque **borra los usuarios y crea de nuevo** los dos usuarios de prueba (así siempre existen, como indica la guía).
- El método privado `crearUsuario(username, password, rol)` arma cada `Usuario` y lo guarda.
- La contraseña **nunca se guarda en texto plano**: se guarda el hash BCrypt (`passwordEncoder.encode(...)`).

#### `ProductoInitializer.java` — Catálogo inicial

- Si la tabla `producto` está **vacía**, carga los **9 productos** de la tienda: Manzanas Fuji, Naranjas Valencia, Plátanos Cavendish, Zanahorias Orgánicas, Espinacas Frescas, Pimientos Tricolores, Miel Orgánica, Quinua Orgánica y Leche Entera.
- Si ya hay productos, **no hace nada**, así no se pierden los cambios hechos desde el panel de administración.
- El método privado `guardar(...)` arma cada `Producto` y lo guarda.

#### `OpenApiConfig.java` — Configuración de Swagger

No tiene código dentro de la clase: solo **anotaciones** que configuran la documentación.

- **`@OpenAPIDefinition(info = @Info(...))`**: título ("API HuertoHogar"), versión y descripción que aparecen arriba en Swagger.
- **`@SecurityScheme(name = "bearerAuth", type = HTTP, scheme = "bearer", bearerFormat = "JWT")`**: le dice a Swagger que la API usa tokens JWT. Esto hace aparecer el botón **Authorize** para pegar el token.

En `ProductoController`, los métodos `crear`, `actualizar` y `eliminar` llevan **`@SecurityRequirement(name = "bearerAuth")`**. Por eso en Swagger aparecen con un **candado** y, después de autorizar, envían el token automáticamente. Los `GET` no lo llevan porque son públicos.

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
  -d '{"nombre":"Tomates","categoria":"Verduras Orgánicas","precio":1300,"descuento":0,"stock":20,"unidad":"kg","imagenUrl":"img/pimentones.jpg"}'
```

**Eliminar un producto:**
```bash
curl -X DELETE http://localhost:8080/api/productos/10 \
  -H "Authorization: Bearer AQUI_VA_EL_TOKEN"
```

---

## 8. Cómo se conecta con el frontend

- En desarrollo, el frontend (Vite, puerto **5173**) **reenvía** todas las rutas `/api` al backend en el puerto **8080** (configurado en `vite.config.js` del frontend).
- El archivo `src/js/api.js` del frontend hace todas las llamadas:
  - Las lecturas de productos van **sin token**.
  - Crear, editar y eliminar envían el header `Authorization: Bearer <token>`.
  - Si el backend responde 401, 403 o 500 en una petición con token, el frontend cierra la sesión y lleva al login con el aviso "Tu sesión expiró".
- El login del frontend primero prueba con el backend y guarda el token en la sesión. Según el **rol** de la respuesta: `ADMIN` va al panel de administración; `USER` entra a la tienda como cliente.

---

## 9. Errores comunes

| Síntoma | Causa probable | Solución |
|---|---|---|
| `Communications link failure` al arrancar | MySQL no está corriendo | Abrir Docker Desktop y ejecutar `docker compose up -d` |
| `Port 8080 was already in use` | Ya hay otro backend corriendo | Detener el otro proceso |
| Login responde 403 | El filtro intercepta el login | Revisar `shouldNotFilter()` en `JwtFilter` |
| Login responde 401 siempre | Columna `password` muy corta o contraseña mal cifrada | La columna debe aceptar al menos 60 caracteres |
| Crear/editar responde 403 | Falta el token, no empieza con `Bearer `, o el token es de rol `USER` | Enviar el header `Authorization: Bearer <token>` con un token de `admin` |
| Crear/editar responde 500 después de reiniciar | El token fue firmado con la clave anterior | Iniciar sesión otra vez |
| El navegador muestra error de CORS | El frontend no está en `localhost:5173` | Agregar su dirección en `SecurityConfig` y en los `@CrossOrigin` |
| Las tildes se ven raras en la consola de MySQL | Solo es la consola; los datos están bien en UTF-8 | Usar `--default-character-set=utf8mb4` o un cliente gráfico |

---

## 10. Limitaciones actuales

- **La clave del token se genera en cada arranque:** al reiniciar el backend hay que volver a iniciar sesión.
- **No hay registro de usuarios en el backend:** los usuarios `admin` y `usuario` se crean en `DataInitializer`. Los clientes que se registran en la tienda se guardan en el navegador.
- **`DataInitializer` borra todos los usuarios en cada arranque.** Si se agregan más usuarios al backend, se perderían.
- **Clientes, pedidos, carrito y reseñas** se guardan en el navegador (localStorage del frontend), no en este backend.
- **El stock no se descuenta en el backend** cuando un cliente compra.
- Quedan referencias a **H2** heredadas de la guía (`/h2-console` en la seguridad y el mensaje de la consola). No afectan el funcionamiento.

---

## 11. Preguntas y respuestas

### Pregunta: En el backend, ¿qué son los services? Explica uno de ellos.

**Respuesta:**

**¿Qué es un service?**

Un *service* (servicio) es una clase que contiene **lógica de negocio**: el trabajo que no corresponde ni a recibir peticiones HTTP (eso lo hace el **controller**) ni a leer o guardar en la base de datos (eso lo hace el **repository**). Se marca con la anotación **`@Service`**.

Al tener `@Service`, Spring crea **un solo objeto** de esa clase al arrancar y lo **inyecta** en las clases que lo piden en su constructor. Esto se llama **inyección de dependencias**. Por ejemplo, `AuthController` no hace `new JwtService()`, sino que lo recibe ya creado:

```java
public AuthController(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder, JwtService jwtService) {
    this.jwtService = jwtService;   // Spring entrega el JwtService automáticamente
}
```

**Los services de este backend**

El proyecto tiene **dos** services, ambos en la carpeta `security/`:

| Service | Qué hace | Quién lo usa |
|---|---|---|
| `JwtService` | Crea, lee y valida los tokens JWT | `AuthController` (para crear el token en el login) y `JwtFilter` (para validar el token en cada petición) |
| `CustomUserDetailsService` | Busca un usuario en MySQL por su nombre y lo entrega a Spring Security | `AuthController` (para verificar el login) y `SecurityConfig` (para armar el `AuthenticationManager`) |

> Los productos **no tienen service**: `ProductoController` llama directamente a `ProductoRepository`, porque solo guarda y lee datos sin reglas adicionales. Si más adelante se agregan reglas (por ejemplo, "no permitir stock negativo" o "descontar stock al comprar"), lo correcto sería crear un `ProductoService` y poner esa lógica ahí.

**Explicación detallada de `JwtService`**

`JwtService` es el encargado de todo lo relacionado con los **tokens JWT**: los fabrica cuando alguien inicia sesión y los revisa cuando llegan en una petición.

```java
@Service
public class JwtService {
    private static final SecretKey SECRET_KEY = Jwts.SIG.HS256.key().build();
    private static final long EXPIRATION_TIME = 86400000; // 1 día
```

- **`SECRET_KEY`**: clave secreta con la que se **firman** los tokens usando el algoritmo **HS256**. Solo el servidor la conoce. Se genera al azar cada vez que arranca el backend.
- **`EXPIRATION_TIME`**: duración del token, 86.400.000 ms = **24 horas**.

Sus métodos:

1. **`generateToken(String username, String rol)`**: crea el token.
   ```java
   return Jwts.builder()
           .subject(username)                     // a quién pertenece el token ("admin")
           .claim("rol", rol)                     // su rol ("ADMIN" o "USER")
           .issuedAt(new Date())                  // cuándo se creó
           .expiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME)) // cuándo vence
           .signWith(SECRET_KEY)                  // firma con la clave secreta
           .compact();                            // lo convierte en texto "xxxxx.yyyyy.zzzzz"
   ```
   Lo llama `AuthController` cuando el usuario y la contraseña son correctos, y el token resultante se envía al frontend.

2. **`extractClaims(String token)`** (privado): abre el token.
   ```java
   return Jwts.parser()
           .verifyWith(SECRET_KEY)   // comprueba que la firma sea del servidor
           .build()
           .parseSignedClaims(token) // lee el token
           .getPayload();            // devuelve el contenido (usuario, fechas)
   ```
   Si alguien modificó el token o fue firmado con otra clave, aquí se **lanza una excepción** y el token se rechaza.

3. **`extractUsername(String token)`**: devuelve el usuario guardado en el token (el `subject`). Lo usa `JwtFilter` para saber quién hace la petición.

4. **`isTokenExpired(String token)`** (privado): compara la fecha de vencimiento del token con la fecha actual.

5. **`validateToken(String token, String username)`**: devuelve `true` solo si el usuario del token coincide **y** el token no ha vencido. `JwtFilter` lo usa antes de marcar la petición como autenticada.

**En resumen:** `JwtService` reúne en un solo lugar toda la lógica de los tokens. Así, el controlador del login y el filtro de seguridad no necesitan saber cómo se firma o se lee un JWT: solo llaman a `generateToken` o a `validateToken`. Si mañana se quisiera cambiar la duración del token o el algoritmo de firma, se modifica **solo este archivo**.

---

### Pregunta: Hacer una operación CRUD en Swagger.

**Respuesta:**

**¿Qué es Swagger?**

**Swagger UI** es una página web que se genera **automáticamente** a partir del código del backend. Muestra todos los endpoints de la API y permite **probarlos desde el navegador**, sin usar Postman ni el frontend. En este proyecto se agregó con la librería **springdoc-openapi** (ver `pom.xml` y `OpenApiConfig.java`).

**CRUD** son las cuatro operaciones básicas sobre los datos:

| Letra | Operación | Método HTTP | Endpoint en este backend |
|---|---|---|---|
| **C** | Create (crear) | `POST` | `/api/productos` |
| **R** | Read (leer) | `GET` | `/api/productos` y `/api/productos/{id}` |
| **U** | Update (actualizar) | `PUT` | `/api/productos/{id}` |
| **D** | Delete (eliminar) | `DELETE` | `/api/productos/{id}` |

**Antes de empezar**

1. MySQL corriendo: `docker compose up -d`.
2. Backend corriendo: `mvn spring-boot:run` (o `DemoApplication` desde IntelliJ).
3. Abrir en el navegador: **http://localhost:8080/swagger-ui.html**

Se verán dos grupos:
- **auth-controller**: `POST /api/auth/login`
- **producto-controller**: los 5 endpoints de productos. Los que tienen **candado** 🔒 (`POST`, `PUT`, `DELETE`) necesitan token.

Para usar cualquier endpoint en Swagger: se hace clic en él para abrirlo, luego en **Try it out**, se completan los datos y se presiona **Execute**. Abajo aparece la respuesta (**Server response**) con su código y el JSON.

---

**Paso 1 — Obtener el token (login)**

Como crear, actualizar y eliminar están protegidos, primero hay que iniciar sesión.

1. Abrir **`POST /api/auth/login`** → **Try it out**.
2. En **Request body** escribir:
   ```json
   {
     "username": "admin",
     "password": "admin123"
   }
   ```
3. **Execute**. Respuesta esperada, código **200**:
   ```json
   {
     "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbiIs...",
     "username": "admin",
     "rol": "ADMIN"
   }
   ```
4. **Copiar el token** (solo el texto, sin las comillas).

**Paso 2 — Autorizar Swagger con el token**

1. Hacer clic en el botón **Authorize** 🔓 (arriba a la derecha).
2. En **bearerAuth (http, Bearer)**, en el campo **Value**, pegar el token.
   - **Pegar solo el token, sin escribir "Bearer "**: Swagger lo agrega solo.
3. **Authorize** → **Close**. El candado queda cerrado 🔒.

Desde ahora, Swagger envía automáticamente el header `Authorization: Bearer <token>` en los endpoints protegidos.

---

**Paso 3 — C: Crear un producto (`POST /api/productos`)**

1. Abrir **`POST /api/productos`** → **Try it out**.
2. Reemplazar el **Request body** por:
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
   No hace falta enviar `id`: la base de datos lo asigna. (Si el ejemplo de Swagger trae `"id": 0`, se puede dejar; el backend lo ignora.)
3. **Execute**. Respuesta esperada, código **200**, con el producto creado y su **`id` nuevo**:
   ```json
   {
     "id": 10,
     "nombre": "Tomates Cherry",
     "descripcion": "Tomates dulces de invernadero.",
     "categoria": "Verduras Orgánicas",
     "precio": 1300.0,
     "descuento": 0,
     "stock": 20,
     "unidad": "kg",
     "origen": "Quillota",
     "practicas": null,
     "impacto": null,
     "imagenUrl": "img/pimentones.jpg"
   }
   ```
4. **Anotar el `id`** (en el ejemplo, `10`; puede ser otro número). Se usa en los pasos siguientes.

**Paso 4 — R: Leer productos (`GET`)**

*Leer todos:*
1. Abrir **`GET /api/productos`** → **Try it out** → **Execute** (el parámetro `categoria` se deja vacío).
2. Respuesta **200** con la lista completa: los 9 productos iniciales más "Tomates Cherry".

*Leer uno por id:*
1. Abrir **`GET /api/productos/{id}`** → **Try it out**.
2. En **id** escribir el número anotado (ej: `10`) → **Execute**.
3. Respuesta **200** con el producto.

*Filtrar por categoría (opcional):* en `GET /api/productos`, escribir `Verduras Orgánicas` en **categoria** → **Execute**.

> Estos endpoints no tienen candado: funcionan aunque no se haya hecho el Paso 2.

**Paso 5 — U: Actualizar el producto (`PUT /api/productos/{id}`)**

1. Abrir **`PUT /api/productos/{id}`** → **Try it out**.
2. En **id** escribir el número anotado (ej: `10`).
3. En **Request body** enviar el producto **completo** con los cambios. Aquí se baja el precio, se agrega un 10% de descuento y se cambia el stock:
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
   > `PUT` reemplaza **todos** los campos: si un campo no se envía, queda vacío (`null`). Por eso se manda el producto completo.
4. **Execute**. Respuesta **200** con el producto actualizado (`"precio": 1100.0`, `"descuento": 10`, `"stock": 15`).
5. Para comprobarlo, repetir `GET /api/productos/{id}`. El cambio también se ve en la tienda (frontend) y en la tabla `producto` de MySQL.

**Paso 6 — D: Eliminar el producto (`DELETE /api/productos/{id}`)**

1. Abrir **`DELETE /api/productos/{id}`** → **Try it out**.
2. En **id** escribir el número anotado (ej: `10`) → **Execute**.
3. Respuesta esperada: código **204 No Content** (sin cuerpo). Significa que se eliminó correctamente.
4. Para comprobarlo, ejecutar `GET /api/productos/{id}` con el mismo id: ahora responde **404 Not Found**.

---

**Resumen de respuestas esperadas**

| Paso | Operación | Código esperado |
|---|---|---|
| 1 | Login | **200** + token |
| 3 | Crear | **200** + producto con `id` |
| 4 | Leer todos / uno | **200** |
| 5 | Actualizar | **200** + producto actualizado |
| 6 | Eliminar | **204** |
| 6 | Leer el eliminado | **404** |

**Si algo falla**

| Código | Causa | Solución |
|---|---|---|
| **401** en el login | Usuario o contraseña incorrectos | Usar `admin` / `admin123` |
| **403** al crear, actualizar o eliminar | No se hizo **Authorize**, se pegó el token con "Bearer " delante, o el token es de `usuario` (rol USER) | Repetir los Pasos 1 y 2 con `admin`, pegando solo el token |
| **500** al crear, actualizar o eliminar | El token es de antes de reiniciar el backend (la clave cambia en cada arranque) | Repetir los Pasos 1 y 2 |
| **404** al leer, actualizar o eliminar | No existe un producto con ese `id` | Revisar el `id` con `GET /api/productos` |
| **400** al crear o actualizar | El JSON está mal escrito (falta una coma o una comilla) | Revisar el Request body |

**¿Cómo funciona por dentro?**

- La librería **springdoc-openapi** revisa los controladores (`@RestController`, `@GetMapping`, `@PostMapping`, etc.) y genera una descripción de la API en formato **OpenAPI** en http://localhost:8080/v3/api-docs. Swagger UI dibuja la página a partir de ese JSON.
- **`OpenApiConfig.java`** define el título y el esquema de seguridad `bearerAuth`, que hace aparecer el botón **Authorize**.
- **`@SecurityRequirement(name = "bearerAuth")`** en `crear`, `actualizar` y `eliminar` les pone el candado y hace que Swagger envíe el token.
- En **`SecurityConfig`** se dejaron públicas las rutas de Swagger (`/swagger-ui/**`, `/v3/api-docs/**`); si no, la página respondería 403.

---

### Pregunta: Crear un token en el rol de usuarios.

**Respuesta:**

**¿Qué es un rol?**

Un **rol** indica **qué puede hacer** un usuario. Este backend tiene dos roles, definidos en `Rol.java`:

| Rol | Usuario de prueba | Permisos |
|---|---|---|
| `ADMIN` | `admin` / `admin123` | Ver, crear, editar y eliminar productos |
| `USER` | `usuario` / `usuario123` | Ver productos y consultar su propio token (`/api/auth/me`). **No** puede crear, editar ni eliminar productos |

El rol se guarda en la columna `rol` de la tabla `usuario` y **viaja dentro del token**. Así, en cada petición el backend sabe quién es el usuario y qué rol tiene sin volver a consultar la base de datos.

**¿Cómo se crea el token con el rol? (código)**

1. **`AuthController.login`** verifica usuario y contraseña. Luego obtiene el rol del usuario (`CustomUserDetailsService` lo entrega como `ROLE_USER`) y llama a:
   ```java
   String rol = rolDe(userDetails.getAuthorities());   // "ROLE_USER" → "USER"
   String token = jwtService.generateToken(username, rol);
   ```
2. **`JwtService.generateToken`** guarda el rol dentro del token como un dato extra (*claim*):
   ```java
   return Jwts.builder()
           .subject(username)        // "usuario"
           .claim("rol", rol)        // "USER"
           .issuedAt(new Date())
           .expiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
           .signWith(SECRET_KEY)
           .compact();
   ```
3. Cuando el token vuelve en una petición, **`JwtFilter`** lee el rol con `jwtService.extractRol(token)` y le dice a Spring que el usuario tiene `ROLE_USER`.
4. **`SecurityConfig`** decide con ese rol: las rutas con `hasRole("ADMIN")` responden **403** a un `USER`.

---

**Paso a paso en Swagger** (http://localhost:8080/swagger-ui.html)

**Paso 1 — Crear el token de rol USER (login)**

1. Abrir **`POST /api/auth/login`** → **Try it out**.
2. En **Request body** escribir:
   ```json
   {
     "username": "usuario",
     "password": "usuario123"
   }
   ```
3. **Execute**. Respuesta esperada, código **200**:
   ```json
   {
     "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1c3VhcmlvIiwicm9sIjoiVVNFUiIs...",
     "username": "usuario",
     "rol": "USER"
   }
   ```
   El campo **`"rol": "USER"`** confirma que el token se creó con el rol de usuario.
4. **Copiar el token** (sin las comillas).

**Paso 2 — Ver qué hay dentro del token (opcional)**

Un JWT no está cifrado, solo **firmado**: su contenido se puede leer.

1. Abrir **https://jwt.io** y pegar el token en **Encoded**.
2. En **Payload** se ve:
   ```json
   {
     "sub": "usuario",
     "rol": "USER",
     "iat": 1795524554,
     "exp": 1795610954
   }
   ```
   - `sub`: el usuario dueño del token.
   - `rol`: su rol.
   - `iat` / `exp`: fecha de creación y de vencimiento (24 horas después), en segundos.

> Aunque cualquiera puede **leer** el token, nadie puede **cambiarlo** (por ejemplo, poner `"rol": "ADMIN"`): la firma dejaría de coincidir y el backend lo rechazaría.

**Paso 3 — Autorizar Swagger con el token de USER**

1. Clic en **Authorize** 🔓.
2. En **Value** pegar el token (solo el token, sin "Bearer ").
3. **Authorize** → **Close**.

**Paso 4 — Comprobar el token (`GET /api/auth/me`)**

1. Abrir **`GET /api/auth/me`** → **Try it out** → **Execute**.
2. Respuesta **200**:
   ```json
   { "username": "usuario", "rol": "USER" }
   ```
   El token funciona y pertenece a un usuario con rol `USER`.

**Paso 5 — Comprobar los permisos del rol USER**

| Prueba en Swagger | Resultado con token USER | ¿Por qué? |
|---|---|---|
| `GET /api/productos` | **200** + lista | Ver productos es público |
| `POST /api/productos` (crear) | **403 Forbidden** | Crear exige rol `ADMIN` |
| `PUT /api/productos/{id}` (editar) | **403 Forbidden** | Editar exige rol `ADMIN` |
| `DELETE /api/productos/{id}` (eliminar) | **403 Forbidden** | Eliminar exige rol `ADMIN` |

El **403** demuestra que el token es válido (el usuario sí está autenticado) pero su rol **no tiene permiso**.

**Paso 6 — Comparar con un token de rol ADMIN**

1. Repetir el Paso 1 con `admin` / `admin123`. La respuesta trae `"rol": "ADMIN"`.
2. Clic en **Authorize** → **Logout** → pegar el nuevo token → **Authorize**.
3. `GET /api/auth/me` responde `{ "username": "admin", "rol": "ADMIN" }`.
4. Ahora `POST`, `PUT` y `DELETE` de productos **sí funcionan** (200 / 204), como en la pregunta del CRUD.

---

**Resumen**

| | Token de `usuario` | Token de `admin` |
|---|---|---|
| Respuesta del login | `"rol": "USER"` | `"rol": "ADMIN"` |
| Contenido del token | `"rol": "USER"` | `"rol": "ADMIN"` |
| `GET /api/auth/me` | 200 | 200 |
| `GET /api/productos` | 200 | 200 |
| Crear / editar / eliminar productos | **403** | 200 / 204 |

**Archivos que participan**

| Archivo | Qué hace con el rol |
|---|---|
| `model/Rol.java` | Define los roles `ADMIN` y `USER` |
| `model/Usuario.java` | Guarda el rol de cada usuario en la columna `rol` |
| `config/DataInitializer.java` | Crea `admin` (ADMIN) y `usuario` (USER) al arrancar |
| `security/CustomUserDetailsService.java` | Entrega el rol a Spring como `ROLE_ADMIN` / `ROLE_USER` |
| `controller/AuthController.java` | Crea el token con el rol y lo devuelve en el login; `/me` muestra el rol del token |
| `security/JwtService.java` | Guarda el rol dentro del token (`claim`) y lo lee (`extractRol`) |
| `security/JwtFilter.java` | Lee el rol del token en cada petición y se lo pasa a Spring |
| `security/SecurityConfig.java` | Exige `hasRole("ADMIN")` para crear, editar y eliminar productos |
