#!/bin/bash
# 4 bases (test y prod de cada proyecto), cada una con su propio usuario:
# el de test no puede tocar prod, ni un proyecto la base del otro.

crear() {
    local base=$1 usuario=$2 pass=$3
    MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot <<SQL
CREATE DATABASE IF NOT EXISTS \`$base\` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER IF NOT EXISTS '$usuario'@'%' IDENTIFIED BY '$pass';
GRANT ALL PRIVILEGES ON \`$base\`.* TO '$usuario'@'%';
SQL
    echo "Base $base lista para $usuario"
}

crear ruta_viva            ruta_prod   "$RUTA_PROD_PASS"
crear ruta_viva_test       ruta_test   "$RUTA_TEST_PASS"
crear closet_circular      closet_prod "$CLOSET_PROD_PASS"
crear closet_circular_test closet_test "$CLOSET_TEST_PASS"
