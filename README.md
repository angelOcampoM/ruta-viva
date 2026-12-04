# Ruta Viva

Ruta Viva muestra en un mapa, en tiempo real, dónde va cada ruta de transporte público de Cuernavaca. Los choferes comparten la posición oficial de su unidad y los pasajeros ayudan con su ubicación y sus reportes.

- **Front:** React + Leaflet. Es una PWA: se instala y funciona sin conexión.
- **API:** Spring Boot 4 (Java 25), Spring Security con JWT y WebSocket.
- **Datos:** MySQL 8 y Redis 7.
- **Despliegue:** Docker Compose en una EC2, Jenkins (pipelines de test y prod), nginx como proxy inverso con HTTPS de Let's Encrypt y dominio de DuckDNS.

## Roles

| Rol | Qué puede hacer |
| --- | --- |
| SuperAdmin | Alta, cambios y bajas de rutas (dibujando el trazo), paradas y usuarios. Revisa y elimina reportes |
| Chofer | Inicia y termina turno en su ruta asignada |
| Pasajero | Ve el mapa y los tiempos, comparte su ubicación y manda reportes |

El registro público siempre crea pasajeros. El primer SuperAdmin se crea al arrancar con `ENV_ADMIN_CORREO` y `ENV_ADMIN_PASS`.

Seguridad: contraseñas con BCrypt, tokens de 8 horas, validación de datos en la API, permisos por rol en cada endpoint y espera de 5 minutos después de 5 contraseñas incorrectas. El rol se consulta en la base en cada petición, así que desactivar una cuenta la saca de inmediato.

## Arquitectura

La infraestructura de `infra/` es compartida por los dos proyectos de la EC2 (Ruta Viva y Closet Circular).

```
                       rutaviva-angel.duckdns.org
                                  │ 80 / 443
EC2 ─ Docker        nginx (único con HTTPS) ◄── certificados de certbot
                                  │ HTTP
   /rutaviva/       /rutaviva-api/       :8090  :8091   prod
   /rutaviva-test/  /rutaviva-test-api/  :8092  :8093   test
   /closet/         /closet-api/         :8094  :8095   prod
   /closet-test/    /closet-test-api/    :8096  :8097   test
                                  │
                    MySQL 8 (ruta-net y closet-net)
                    ruta_viva, ruta_viva_test, closet_circular, closet_circular_test
```

- **Redes aisladas:** las APIs de cada proyecto comparten una red con MySQL y no ven a las del otro proyecto.
- **Bases:** cada ambiente tiene su base y su usuario. El de test no puede entrar a prod. `root` no entra desde internet.
- **Security Group:** solo 22, 80, 443, 8080 (Jenkins) y 3306 (MySQL). Los puertos 809x quedan cerrados.

## Flujo de ramas

```
main (subida inicial, no se toca)    develop ──PR──► test ──PR──► prod
```

| Rama | Ambiente | Pipeline | Credencial | Base |
| --- | --- | --- | --- | --- |
| `develop` | tu computadora | no lleva | no lleva | `docker-compose.dev.yml` |
| `test` | `/rutaviva-test/` | `ruta-viva-test` | `ruta-env-test` | `ruta_viva_test`, con datos de ejemplo |
| `prod` | `/rutaviva/` | `ruta-viva-prod` | `ruta-env-prod` | `ruta_viva`, sin datos de ejemplo |

Los dos pipelines usan el mismo `Jenkinsfile`: la rama decide el ambiente. Hay un solo webhook por repositorio.

## Desarrollo local

```
docker compose -f docker-compose.dev.yml up -d
cd servicio && mvn spring-boot:run      # API en :8080
cd cliente && npm install && npm run dev
```

El SuperAdmin local es `admin@rutaviva.local` con la contraseña `admin-local`.

---

# Guía: instancia nueva desde cero

> **Reglas de oro** (de lo que nos pasó en clase):
>
> 1. Los comandos de la EC2 van **dentro de la EC2**, después del `ssh`, no en CloudShell.
> 2. Pega **un comando a la vez**. No pegues la salida de la terminal como si fuera comando.
> 3. En el navegador usa la **IP pública o elástica**, nunca la privada (172.31.x.x).
> 4. Si editas `nginx/default.conf`, aplica el cambio con `docker compose up -d --force-recreate nginx`, no con `reload`.

## 1. Crear la instancia (Notion → "EC2 en AWS")

En el Learner Lab entra a EC2 → **Lanzar instancia**:

| Campo | Valor |
| --- | --- |
| Nombre | `ruta-viva-server` |
| AMI | **Ubuntu Server 24.04 LTS** (apto para la capa gratuita) |
| Tipo de instancia | El Notion deja `t3.micro`. Ver nota abajo. |
| Par de claves | Nuevo, tipo **RSA**, formato **.pem** (Mac) o **.ppk** (Windows/PuTTY), ej. `ruta-viva-key` |
| Configuración de red | ✅ Crear grupo de seguridad · ✅ Permitir tráfico SSH desde **Cualquier lugar 0.0.0.0/0** |
| Almacenamiento | **64 GiB**, un solo volumen |

> **Nota sobre el tipo:** `t3.micro` tiene 1 GB de RAM. Ruta Viva corre Jenkins + MySQL + Redis + Spring y además compila Maven y npm en la misma máquina; con 1 GB el build se cae aunque haya swap. Usa **t3.medium** (4 GB) o, como mínimo, **t3.small** (2 GB). Si el profe exige `t3.micro`, deja el swap del script y espera builds lentos.

Guarda bien la llave: si se pierde, ya no hay forma de entrar a la instancia.

### Grupo de seguridad (Notion → "Grupo de seguridad en EC2")

Instancia → pestaña **Seguridad** → clic en el grupo → **Editar reglas de entrada** → **Agregar regla**:

| Tipo | Intervalo de puertos | Origen | Descripción |
| --- | --- | --- | --- |
| SSH | 22 | 0.0.0.0/0 | (ya viene) |
| TCP personalizado | 8080 | Anywhere-IPv4 0.0.0.0/0 | Jenkins |
| TCP personalizado | 80 | Anywhere-IPv4 0.0.0.0/0 | HTTP (nginx/certbot) |
| TCP personalizado | 443 | Anywhere-IPv4 0.0.0.0/0 | HTTPS (nginx) |
| MYSQL/Aurora | 3306 | Anywhere-IPv4 0.0.0.0/0 | MySQL |

Dale **Guardar reglas**. Los puertos 8090 a 8097 **no** se abren: solo nginx habla con las apps.

## 2. IP elástica y DuckDNS

1. En EC2, ve a **Direcciones IP elásticas**.
   - Si quieres conservar el dominio de antes, selecciona la IP elástica vieja y usa **Disociar**. Después usa **Asociar** con la instancia nueva.
   - Si no, usa **Asignar** para crear una nueva y luego **Asociar** con la instancia nueva.
2. En [duckdns.org](https://www.duckdns.org), escribe la IP elástica en tu subdominio y dale **update ip**. Debe salir *success*.

## 3. Conectarse e instalar todo

Desde CloudShell, sube el `.pem` (Acciones → Cargar archivo) y luego:

```
mkdir -p certs
mv ruta-viva-key.pem certs/
chmod 400 certs/ruta-viva-key.pem
ssh -i certs/ruta-viva-key.pem ubuntu@TU_IP_ELASTICA
```

Ya **dentro de la EC2**:

```
git clone https://github.com/TU_USUARIO/ruta-viva.git
cd ruta-viva
bash scripts/setup-ec2.sh
```

Si el repo es privado, Git te pide usuario y contraseña. En la contraseña pega tu token de GitHub.

Al terminar, el script imprime la contraseña inicial de Jenkins. Cópiala, sal con `exit` y vuelve a entrar con `ssh` para que `docker` funcione sin `sudo`.

## 4. Infraestructura: proxy, certbot y MySQL

Se levanta una vez y **antes** que los pipelines, porque crea las redes `ruta-net` y `closet-net`. En la EC2:

```
mkdir -p ~/environment
cp -r ~/ruta-viva/infra/* ~/environment/
cp ~/ruta-viva/infra/.env.example ~/environment/.env
cd ~/environment
nano .env
```

Llena las 5 contraseñas (solo letras y números). Con un dominio nuevo, primero saca el certificado:

```
cp nginx/default.http.conf nginx/default.conf
sed -i 's/TU_DOMINIO/rutaviva-angel/g' nginx/default.conf
docker compose up -d nginx
docker compose run --rm --entrypoint certbot certbot certonly --webroot -w /var/www/certbot -d rutaviva-angel.duckdns.org --email TU_CORREO --agree-tos --no-eff-email
```

Ya con certificado:

```
cp nginx/default.https.conf nginx/default.conf
sed -i 's/TU_DOMINIO/rutaviva-angel/g' nginx/default.conf
docker compose up -d --force-recreate
docker exec nginx nginx -t
docker logs mysql 2>&1 | grep Base
docker compose run --rm --entrypoint certbot certbot renew --dry-run
```

Deben salir `test is successful`, 4 líneas `Base ... lista` y `all simulated renewals succeeded`. Para que nginx tome los certificados renovados, en `crontab -e`: `0 4 * * 1 docker exec nginx nginx -s reload`.

> Cada vez que cambies `default.conf`, reinicia el proxy: `docker compose up -d --force-recreate nginx`.

## 5. Jenkins

1. Abre `http://TU_IP_ELASTICA:8080`, desbloquéalo, instala los plugins sugeridos y **GitHub Integration**.
2. **Administrar Jenkins → Nodes → Built-In Node → Configurar**: deja *Number of executors* en `1`. Con 4 GB de RAM conviene un build a la vez.
3. **Credentials → (global) → Add credentials**:

   | ID | Tipo | Contenido |
   | --- | --- | --- |
   | `1` | Username with password | Usuario de GitHub + token con scope `repo` |
   | `ruta-env-test` | Secret file | `.env` de test (ver `.env.example`) |
   | `ruta-env-prod` | Secret file | `.env` de prod |

4. Crea 2 jobs de tipo **Pipeline**, con *GitHub hook trigger for GITScm polling* y *Pipeline script from SCM* (Git, credencial `1`, Script Path `Jenkinsfile`):

   | Job | Branch |
   | --- | --- |
   | `ruta-viva-test` | `*/test` |
   | `ruta-viva-prod` | `*/prod` |

5. GitHub → **Settings → Webhooks**: un solo webhook a `http://TU_IP_ELASTICA:8080/github-webhook/`, `application/json`, solo *push*.
6. Dale **Construir ahora** una vez a cada job. El webhook solo dispara jobs que ya corrieron al menos una vez.

## Problemas comunes

| Síntoma | Causa | Solución |
| --- | --- | --- |
| `System has not been booted with systemd` | Estás en CloudShell | Entra primero con `ssh` |
| `permission denied ... docker.sock` en Jenkins | Jenkins no está en el grupo docker | `sudo usermod -aG docker jenkins` y luego `sudo systemctl restart jenkins` |
| `docker: permission denied` como ubuntu | No volviste a entrar después del script | `exit` y luego `ssh` de nuevo |
| `nginx -t` falla en una línea que ya no existe | El contenedor ve el archivo viejo | `docker compose up -d --force-recreate nginx` |
| certbot: `Read-only file system` | Volúmenes de certbot con `:ro` | Quita `:ro` solo en el servicio certbot |
| `REMOTE HOST IDENTIFICATION HAS CHANGED` | Misma IP, instancia nueva | `ssh-keygen -R TU_IP_ELASTICA` |
| El botón "Voy en esta ruta" no hace nada | Abriste por http o por IP | Usa `https://TU_DOMINIO.duckdns.org/rutaviva/` |
| Build de Jenkins muy lento o se cae | Poca RAM | Revisa `free -h`; el script crea 2 GB de swap |
| Webhook en GitHub con ❌ | Puerto 8080 cerrado o falta la `/` final | Revisa el Security Group y la URL `.../github-webhook/` |
| La API no conecta a MySQL | Usaste `localhost` o la contraseña no es la de `~/environment/.env` | `ENV_DB_HOST=database` y revisa `ENV_DB_PASS` |
| `network ruta-net declared as external, but could not be found` | Falta la infraestructura | Levanta primero `~/environment` |
| 502 Bad Gateway | El contenedor está apagado o Spring sigue arrancando | Espera 1 min y revisa `docker ps` |
