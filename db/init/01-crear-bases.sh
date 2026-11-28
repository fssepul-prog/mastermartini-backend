#!/bin/bash
# Docker lo ejecuta una sola vez, al crear MySQL por primera vez.
# Crea una base y un usuario por microservicio; cada usuario solo tiene permisos sobre su propia base.
set -euo pipefail

crear() {
  local base="$1" usuario="$2" clave="$3"
  if [ -z "$clave" ]; then
    echo "Falta la contraseña de $usuario en .env" >&2
    exit 1
  fi
  mysql -uroot -p"$MYSQL_ROOT_PASSWORD" <<SQL
CREATE DATABASE IF NOT EXISTS $base CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS '$usuario'@'%' IDENTIFIED BY '$clave';
GRANT ALL PRIVILEGES ON $base.* TO '$usuario'@'%';
SQL
}

crear mm_usuarios mm_usuarios_app "${USUARIOS_DB_PASSWORD:-}"
crear mm_contenidos mm_contenidos_app "${CONTENIDOS_DB_PASSWORD:-}"
crear mm_catalogo mm_catalogo_app "${CATALOGO_DB_PASSWORD:-}"
crear mm_pedidos mm_pedidos_app "${PEDIDOS_DB_PASSWORD:-}"
mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "FLUSH PRIVILEGES;"
