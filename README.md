# Master Martini · Backend

Backend de la app móvil **Master Martini**: cuatro microservicios en Spring Boot, cada uno con su propia base de datos MySQL. La app Android se conecta a ellos mediante una API REST.

> Proyecto académico de **DSY1105 Desarrollo de Aplicaciones Móviles** (Duoc UC).
> Integrantes: Felipe Echeverría · _[integrante 2]_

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

La tabla se completa en cada fase del proyecto.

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
