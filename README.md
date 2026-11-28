# Master Martini · Backend

Backend de la app móvil **Master Martini**: cuatro microservicios en Spring Boot, cada uno con su propia base de datos MySQL. La app Android se conecta a ellos mediante una API REST.

> Proyecto académico de **DSY1105 Desarrollo de Aplicaciones Móviles** (Duoc UC).
> Alumno: Felipe Echeverría
> Profresor: Diego Cares Gonzales

## Microservicios

| Microservicio | Puerto | Base de datos | Responsabilidad |
|---|---|---|---|
| `ms-usuarios` | 8081 | `mm_usuarios` | Cuentas, login, JWT y roles (cliente, vendedor y administrador) |
| `ms-contenidos` | 8082 | `mm_contenidos` | Recetas, videos, cursos y recetas populares |
| `ms-catalogo` | 8083 | `mm_catalogo` | Catálogo de productos e imágenes |
| `ms-pedidos` | 8084 | `mm_pedidos` | Pedidos y gestión del vendedor |

Cada microservicio entra a MySQL con su propio usuario, que solo tiene permisos sobre su propia base. Los microservicios no comparten tablas: cuando uno necesita un dato de otro, lo pide por la API.

**Tecnologías:** Java 21, Spring Boot 4.2, Spring Security, Spring Data JPA, JJWT, MySQL 8, Maven, JUnit 5, Mockito y JaCoCo.

## Endpoints

Todas las rutas empiezan con `/api/v1`.

| Microservicio | Método y ruta | Acceso | Descripción |
|---|---|---|---|
| Todos | `GET /api/v1/estado` | Público | Indica si el microservicio está encendido |
| ms-usuarios | `POST /api/v1/auth/registro` | Público | Crea una cuenta de cliente y devuelve su token |
| ms-usuarios | `POST /api/v1/auth/login` | Público | Inicia sesión y devuelve el token (JWT, 1 hora) |
| ms-usuarios | `GET /api/v1/usuarios/me` | Con sesión | Datos de la propia cuenta |
| ms-usuarios | `POST /api/v1/usuarios/me/eliminacion` | Cliente | Programa la eliminación de la propia cuenta a 12 días; se confirma con el correo |
| ms-usuarios | `DELETE /api/v1/usuarios/me/eliminacion` | Cliente | Cancela la eliminación programada |
| ms-usuarios | `GET /api/v1/usuarios` | Administrador | Lista todas las cuentas |
| ms-usuarios | `POST /api/v1/usuarios` | Administrador | Crea una cuenta con cualquier rol |
| ms-usuarios | `PUT /api/v1/usuarios/{id}/rol` | Administrador | Cambia el rol (cliente, vendedor o administrador) |
| ms-usuarios | `POST /api/v1/usuarios/{id}/eliminacion` | Administrador | Programa la eliminación a 12 días; la cuenta queda suspendida |
| ms-usuarios | `DELETE /api/v1/usuarios/{id}/eliminacion` | Administrador | Cancela la eliminación programada |
| ms-pedidos | `GET /api/v1/pedidos/pendientes/cantidad?usuarioId=` | Cliente (propio) o administrador | Pedidos pendientes de un cliente; ms-usuarios lo consulta antes de eliminar una cuenta |

Sin token, las rutas protegidas responden **401**; con un rol sin permiso, **403**. Los errores llegan como `{"error": "..."}` y los de validación incluyen `"campos"` con el mensaje de cada campo.

### Reglas de las cuentas

- Desde la app solo se registran clientes. Las cuentas de vendedor y administrador las crea un administrador.
- La eliminación se ejecuta **12 días** después de pedirla (tarea diaria a las 03:00). Si la pide el cliente, puede iniciar sesión y cancelarla; si la pide un administrador, la cuenta queda suspendida.
- No se puede eliminar una cuenta con pedidos pendientes, ni el administrador puede eliminarse o cambiar su propio rol. Siempre queda al menos un administrador.
- Un token antiguo deja de servir si la cuenta se suspende o cambia de rol.

### Administrador por defecto

Al iniciar `ms-usuarios` por primera vez se crea `admin@mastermartini.local` con la contraseña de la variable `ADMIN_PASSWORD`. Si la variable no existe, la cuenta no se crea.

## Requisitos

- JDK 21 o superior. Sirve el que trae Android Studio: `C:\Program Files\Android\Android Studio\jbr`.
- MySQL 8: con **Docker** (recomendado) o con **XAMPP**.

## Configuración

1. Copia `.env.example` como `.env` y completa cada valor. El archivo `.env` no se sube al repositorio.
2. Crea las bases y los usuarios.
   - **Con Docker:**
     ```bash
     docker compose up -d
     ```
     El script `db/init/01-crear-bases.sh` crea las 4 bases y sus usuarios la primera vez.
   - **Con XAMPP:** abre phpMyAdmin, pega el contenido de `db/crear-bases-xampp.sql` en la pestaña SQL y reemplaza cada `CAMBIA_ESTA_CLAVE` por la contraseña de tu `.env`.
3. Define las variables de entorno de cada microservicio antes de iniciarlo. Por ejemplo, en Git Bash para `ms-usuarios`:
   ```bash
   export USUARIOS_DB_PASSWORD=tu_clave
   export JWT_SECRET=tu_secreto_base64
   ```
   Si MySQL no usa el puerto 3306, define también `USUARIOS_DB_URL`. Cada microservicio usa su propio prefijo: `USUARIOS_`, `CONTENIDOS_`, `CATALOGO_` o `PEDIDOS_`.

   Todos los microservicios necesitan el mismo `JWT_SECRET`, y `ms-usuarios` además `ADMIN_PASSWORD`.

   > **Git Bash:** si un valor empieza con `/`, Git Bash lo convierte en una ruta de Windows antes de pasarlo a Java y el microservicio no arranca (`Illegal base64 character: ':'`). Antes de iniciar, ejecuta `export MSYS2_ENV_CONV_EXCL="*"`, o inicia los microservicios desde PowerShell.

## Ejecutar

Cada microservicio se inicia en su propia terminal, desde su carpeta:

```bash
cd ms-usuarios
./mvnw spring-boot:run
```

Para comprobar que está encendido:

```bash
curl http://localhost:8081/api/v1/estado
```

En VS Code también puedes iniciarlos desde el panel **Spring Boot Dashboard** (extensión Spring Boot Extension Pack).

## Pruebas y cobertura

```bash
cd ms-usuarios
./mvnw verify
```

- Las pruebas no necesitan MySQL: usan Mockito y MockMvc.
- `verify` falla si las pruebas cubren **menos del 80 %** de las líneas. Solo se excluye la clase `main` de cada microservicio, que únicamente inicia la aplicación.
- El reporte queda en `target/site/jacoco/index.html`.
