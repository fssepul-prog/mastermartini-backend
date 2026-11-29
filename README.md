# Master Martini · Backend

Backend de la app móvil **Master Martini**: cuatro microservicios en Spring Boot, cada uno con su propia base de datos MySQL. La app Android se conecta a ellos mediante una API REST.

> Proyecto académico de **DSY1105 Desarrollo de Aplicaciones Móviles** (Duoc UC).
>
> Alumno: Felipe Echeverría
>
> Profesor: Diego Cares Gonzales

## Microservicios

| Microservicio | Puerto | Base de datos | Responsabilidad |
|---|---|---|---|
| `ms-usuarios` | 8081 | `mm_usuarios` | Cuentas, login, JWT y roles (cliente, vendedor y administrador) |
| `ms-contenidos` | 8082 | `mm_contenidos` | Recetas, videos, cursos y recetas populares |
| `ms-catalogo` | 8083 | `mm_catalogo` | Catálogo de productos e imágenes |
| `ms-pedidos` | 8084 | `mm_pedidos` | Pedidos, gestión de ventas (vendedor y administrador) y reportes |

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
| ms-usuarios | `PUT /api/v1/usuarios/me/despacho` | Cliente | Guarda la dirección de despacho (calle y número, comuna y región) para las próximas compras |
| ms-usuarios | `GET /api/v1/usuarios` | Administrador | Lista todas las cuentas |
| ms-usuarios | `POST /api/v1/usuarios` | Administrador | Crea una cuenta con cualquier rol |
| ms-usuarios | `PUT /api/v1/usuarios/{id}/rol` | Administrador | Cambia el rol (cliente, vendedor o administrador) |
| ms-usuarios | `POST /api/v1/usuarios/{id}/eliminacion` | Administrador | Programa la eliminación a 12 días; la cuenta queda suspendida |
| ms-usuarios | `DELETE /api/v1/usuarios/{id}/eliminacion` | Administrador | Cancela la eliminación programada |
| ms-contenidos | `GET /api/v1/contenidos?tipo=&categoria=&linea=` | Público | Recetas, videos y cursos, con filtros opcionales |
| ms-contenidos | `GET /api/v1/contenidos/populares?limite=4` | Público | Primero los destacados y luego los más vistos |
| ms-contenidos | `GET /api/v1/contenidos/{id}` | Público | Detalle con ingredientes, módulos y productos que usa (`insumos`) |
| ms-contenidos | `POST /api/v1/contenidos/{id}/visitas` | Público | Suma una visita al abrir el contenido |
| ms-contenidos | `POST /api/v1/contenidos` | Administrador | Crea un contenido |
| ms-contenidos | `PUT /api/v1/contenidos/{id}` | Administrador | Edita un contenido |
| ms-contenidos | `PUT /api/v1/contenidos/{id}/destacado` | Administrador | Marca o desmarca un contenido como destacado |
| ms-contenidos | `DELETE /api/v1/contenidos/{id}` | Administrador | Elimina un contenido |
| ms-catalogo | `GET /api/v1/productos?categoria=&sello=&linea=&texto=` | Público | Catálogo con filtros; `texto` busca en nombre o código sin importar tildes |
| ms-catalogo | `GET /api/v1/productos/{codigo}` | Público | Ficha de un producto |
| ms-catalogo | `GET /api/v1/categorias` | Público | Categorías con la cantidad de productos de cada una |
| ms-catalogo | `POST /api/v1/productos` | Administrador | Crea un producto |
| ms-catalogo | `PUT /api/v1/productos/{codigo}` | Administrador | Edita un producto (el código no cambia) |
| ms-catalogo | `DELETE /api/v1/productos/{codigo}` | Administrador | Elimina un producto |
| ms-catalogo | `POST /api/v1/productos/{codigo}/imagen` | Administrador | Sube la foto (campo `archivo`, JPG o PNG hasta 2 MB) |
| ms-catalogo | `GET /imagenes/{archivo}` | Público | Fotos de los productos guardadas por el servicio |
| ms-pedidos | `POST /api/v1/pedidos` | Cliente | Crea un pedido con los productos del carro (código y cantidad), despacho o retiro, y boleta o factura |
| ms-pedidos | `GET /api/v1/pedidos/mios` | Cliente | Pedidos propios, del más reciente al más antiguo |
| ms-pedidos | `PUT /api/v1/pedidos/{id}/cancelacion` | Cliente | Cancela un pedido propio mientras está pendiente |
| ms-pedidos | `GET /api/v1/pedidos?estado=` | Vendedor o administrador | Todos los pedidos, o solo los de un estado |
| ms-pedidos | `GET /api/v1/pedidos/{id}` | Dueño, vendedor o administrador | Detalle de un pedido |
| ms-pedidos | `PUT /api/v1/pedidos/{id}/estado` | Vendedor o administrador | Avanza el estado del pedido |
| ms-pedidos | `GET /api/v1/reportes/ventas?desde=&hasta=` | Administrador | Reporte de ventas del período (fechas como `2026-11-30`; sin fechas, los últimos 30 días) |
| ms-pedidos | `GET /api/v1/pedidos/pendientes/cantidad?usuarioId=` | Cliente (propio) o administrador | Pedidos sin terminar de un cliente; ms-usuarios lo consulta antes de eliminar una cuenta |

Sin token, las rutas protegidas responden **401**; con un rol sin permiso, **403**. Los errores llegan como `{"error": "..."}` y los de validación incluyen `"campos"` con el mensaje de cada campo.

### Reglas de las cuentas

- Desde la app solo se registran clientes. Las cuentas de vendedor y administrador las crea un administrador.
- La eliminación se ejecuta **12 días** después de pedirla (tarea diaria a las 03:00). Si la pide el cliente, puede iniciar sesión y cancelarla; si la pide un administrador, la cuenta queda suspendida.
- No se puede eliminar una cuenta con pedidos pendientes, ni el administrador puede eliminarse o cambiar su propio rol. Siempre queda al menos un administrador.
- Un token antiguo deja de servir si la cuenta se suspende o cambia de rol.

### Reglas de los pedidos

- El teléfono solo envía el código y la cantidad (de 1 a 200) de cada producto. **ms-pedidos** consulta el nombre, el formato, la línea y el precio vigente a **ms-catalogo**, y los datos del comprador (nombre, teléfono, RUT y tipo de negocio) a **ms-usuarios**, reenviando su token. Cada pedido guarda una copia de esos datos, así no cambia si después cambia el catálogo.
- La dirección es obligatoria solo para **despacho**; la razón social, solo para **factura**. No se cobra dentro de la app: el pago se coordina al confirmar el pedido.
- Estados: **pendiente → confirmado → despachado** (o **listo para retiro**) **→ entregado**. Un pedido pendiente o confirmado se puede cancelar; el cliente solo puede cancelar el suyo mientras está pendiente.
- Un cliente con pedidos sin terminar no puede eliminar su cuenta.

### Reportes de ventas

Solo el administrador. Para el período elegido entrega: total vendido y cantidad de pedidos, ticket promedio, pedidos por estado, los 5 productos más vendidos, ventas por línea de negocio y ventas por tipo de negocio del cliente.

- Los pedidos cancelados cuentan en "pedidos por estado", pero no en lo vendido.
- Cada producto suma en su línea de negocio principal (la primera de su lista).

### Reglas del catálogo y los contenidos

- Cada producto tiene un código de 3 letras, guion y número (ej. `CRE-17`), un formato como `12 x 1 L`, al menos una línea de negocio (`PP` Panadería y Pastelería, `GE` Gelatería, `FS` Food Service, `RT` Retail) y un **precio referencial** desde $100, que corresponde al formato completo.
- Las fotos de los productos se guardan en la carpeta `imagenes/` de `ms-catalogo` (se puede cambiar con la variable `IMAGENES_DIR`).
- Un curso necesita al menos un módulo; una receta o un video necesitan un video.
- Al iniciar por primera vez, `ms-catalogo` carga 150 productos y `ms-contenidos` 6 contenidos de ejemplo.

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

   Los microservicios se llaman entre sí en `localhost`. Si alguno corre en otra dirección, defínela con `PEDIDOS_URL` (para ms-usuarios), y `CATALOGO_URL` y `USUARIOS_URL` (para ms-pedidos).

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

## Despliegue en AWS EC2

El backend está publicado en una instancia **EC2** con Docker: un contenedor de MySQL con las 4 bases y un contenedor por microservicio. La app se conecta a la IP elástica **54.90.118.204**, puertos 8081 a 8084.

| Recurso | Configuración |
|---|---|
| Instancia | Ubuntu Server 24.04 LTS, `t3.medium` (2 vCPU, 4 GB), 20 GB gp3, región us-east-1 |
| IP | Elástica (no cambia al detener y encender la instancia) |
| Grupo de seguridad | Entrada: SSH (22) solo desde la IP del administrador; TCP 8081-8084 desde cualquier lugar. MySQL (3306) **no** está abierto a internet |
| Memoria | Cada microservicio tiene un límite de 400 MB (`mem_limit` en `docker-compose.yml`) |

### Archivos del despliegue

- `Dockerfile`: imagen de un microservicio (Java 21 JRE + su `.jar`). Sirve para los 4; `docker-compose.yml` indica cuál con el argumento `SERVICIO`.
- `docker-compose.yml`: MySQL siempre; los 4 microservicios con el perfil `app`. Dentro de Docker, los microservicios se llaman por su nombre (`http://ms-catalogo:8083`) y entran a MySQL como `mysql:3306`.
- `.dockerignore`: al construir las imágenes solo se envían los `.jar`, nunca el código ni el `.env`.

### Publicar o actualizar el backend

1. Compila los 4 `.jar` en tu computador (en cada carpeta `ms-*`):
   ```bash
   ./mvnw -DskipTests package
   ```
2. Copia al servidor `Dockerfile`, `.dockerignore`, `docker-compose.yml`, `db/init/`, `ms-catalogo/imagenes/` y los 4 `ms-*/target/*.jar`, manteniendo las carpetas, dentro de `~/mastermartini`:
   ```bash
   scp -i mastermartini.pem -r ... ubuntu@54.90.118.204:~/mastermartini/
   ```
3. La primera vez, copia también un `.env` para el servidor. Igual al tuyo, pero con `MYSQL_ROOT_PASSWORD` completo (lo usa Docker para crear las bases).
4. En el servidor, levanta o actualiza todo:
   ```bash
   cd ~/mastermartini
   sudo docker compose --profile app up -d --build
   sudo docker compose --profile app ps
   ```
5. Comprueba desde tu computador: `curl http://54.90.118.204:8081/api/v1/estado` (y 8082, 8083, 8084).

- Los datos de MySQL viven en el volumen `mysql-datos`: no se pierden al actualizar los microservicios ni al reiniciar la instancia (los contenedores vuelven a arrancar solos).
- Las fotos del catálogo, incluidas las que sube el administrador, quedan en `~/mastermartini/ms-catalogo/imagenes`.
- Registros de un microservicio: `sudo docker compose logs -f ms-pedidos`.
- Para no gastar crédito, detén la instancia cuando no se use (**Instance state → Stop**) y vuelve a iniciarla antes de usar la app.

## Pruebas y cobertura

```bash
cd ms-usuarios
./mvnw verify
```

- Las pruebas no necesitan MySQL: usan Mockito y MockMvc.
- `verify` falla si las pruebas cubren **menos del 80 %** de las líneas. Solo se excluye la clase `main` de cada microservicio, que únicamente inicia la aplicación.
- El reporte queda en `target/site/jacoco/index.html`.
