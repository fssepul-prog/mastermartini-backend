-- Para quien use MySQL de XAMPP en vez de Docker: ejecútalo en phpMyAdmin (pestaña SQL).
-- Antes, reemplaza cada CAMBIA_ESTA_CLAVE por la contraseña que pusiste en tu archivo .env.
-- El usuario se crea para 'localhost' y '127.0.0.1', las dos formas en que Java puede conectarse.
-- Crea una base y un usuario por microservicio; cada usuario solo tiene permisos sobre su propia base.

CREATE DATABASE IF NOT EXISTS mm_usuarios CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'mm_usuarios_app'@'localhost' IDENTIFIED BY 'CAMBIA_ESTA_CLAVE';
GRANT ALL PRIVILEGES ON mm_usuarios.* TO 'mm_usuarios_app'@'localhost';

CREATE DATABASE IF NOT EXISTS mm_contenidos CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'mm_contenidos_app'@'localhost' IDENTIFIED BY 'CAMBIA_ESTA_CLAVE';
GRANT ALL PRIVILEGES ON mm_contenidos.* TO 'mm_contenidos_app'@'localhost';

CREATE DATABASE IF NOT EXISTS mm_catalogo CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'mm_catalogo_app'@'localhost' IDENTIFIED BY 'CAMBIA_ESTA_CLAVE';
GRANT ALL PRIVILEGES ON mm_catalogo.* TO 'mm_catalogo_app'@'localhost';

CREATE DATABASE IF NOT EXISTS mm_pedidos CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'mm_pedidos_app'@'localhost' IDENTIFIED BY 'CAMBIA_ESTA_CLAVE';
GRANT ALL PRIVILEGES ON mm_pedidos.* TO 'mm_pedidos_app'@'localhost';

CREATE USER IF NOT EXISTS 'mm_usuarios_app'@'127.0.0.1' IDENTIFIED BY 'CAMBIA_ESTA_CLAVE';
GRANT ALL PRIVILEGES ON mm_usuarios.* TO 'mm_usuarios_app'@'127.0.0.1';
CREATE USER IF NOT EXISTS 'mm_contenidos_app'@'127.0.0.1' IDENTIFIED BY 'CAMBIA_ESTA_CLAVE';
GRANT ALL PRIVILEGES ON mm_contenidos.* TO 'mm_contenidos_app'@'127.0.0.1';
CREATE USER IF NOT EXISTS 'mm_catalogo_app'@'127.0.0.1' IDENTIFIED BY 'CAMBIA_ESTA_CLAVE';
GRANT ALL PRIVILEGES ON mm_catalogo.* TO 'mm_catalogo_app'@'127.0.0.1';
CREATE USER IF NOT EXISTS 'mm_pedidos_app'@'127.0.0.1' IDENTIFIED BY 'CAMBIA_ESTA_CLAVE';
GRANT ALL PRIVILEGES ON mm_pedidos.* TO 'mm_pedidos_app'@'127.0.0.1';

FLUSH PRIVILEGES;
