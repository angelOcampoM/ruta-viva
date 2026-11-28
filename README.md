# Ruta Viva

Ruta Viva muestra en un mapa, en tiempo real, dónde va cada ruta de transporte público de Cuernavaca. Usa la ubicación que comparten los propios pasajeros.

**Stack:**

- **Front:** React + Leaflet.
- **API:** Spring Boot 4 (Java 25, compilado con JDK 26) con WebSocket.
- **Datos:** MySQL 8 y Redis 7.
- **Despliegue:**
  - Docker Compose en una sola instancia EC2.
  - Jenkins despliega en cada push a `test`.
  - HTTPS con nginx, Let's Encrypt (certbot) y DuckDNS sobre una IP elástica.

## Arquitectura

```
Internet ──443/80──► nginx (infra/) ──► :8090 ruta-front (React en nginx)
                         │
                         ├── /api ──► :8091 ruta-api (Spring) ──► ruta-db (MySQL)
                         └── /ws  ──► :8091 ruta-api (WebSocket)  └► ruta-cache (Redis, TTL 30 s)

Jenkins (:8080) ── push a test ──► docker compose build + up
```

En el Security Group solo se abren **22, 80, 443 y 8080**. Los puertos 8090, 8091, 3306 y 6379 quedan cerrados: solo nginx habla con la app.

## Estructura

```
ruta-viva/
├── cliente/              React + Vite + Leaflet  (Dockerfile del Notion: node:24.22.1 → nginx)
├── servicio/             Spring Boot 4, Java 25  (Dockerfile del Notion: maven temurin-26 → JRE 25)
├── infra/                nginx + certbot (se levanta una vez a mano en la EC2)
│   ├── docker-compose.yml
│   └── nginx/default.http.conf, default.https.conf
├── scripts/setup-ec2.sh  instala todo en la instancia nueva
├── docker-compose.yml    la app: front, api, db, cache
├── Jenkinsfile
└── .env.example          copia como .env; en Jenkins es el Secret file "ruta-env"
```

## API

| Método | Ruta | Qué hace |
| --- | --- | --- |
| GET | `/api/rutas` | Lista de rutas |
| GET | `/api/rutas/{id}` | Trazo y paradas |
| GET | `/api/rutas/{id}/unidades` | Unidades activas (Redis) |
| GET | `/api/rutas/{id}/reportes` | Reportes de los últimos 30 min |
| POST | `/api/posiciones` | `{unidadId, rutaId, lat, lng}` |
| DELETE | `/api/posiciones/{unidadId}` | Dejar de compartir |
| GET | `/api/paradas/{id}/eta` | Minutos estimados a la parada |
| POST | `/api/reportes` | `{rutaId, tipo: LLENA \| NO_PASO \| DESVIO, lat, lng}` |
| GET | `/api/health` | 200 si MySQL y Redis responden |

WebSocket STOMP en `/ws`:

- `/topic/ruta/{id}` envía las posiciones.
- `/topic/ruta/{id}/reportes` envía los reportes.

---

# Guía: instancia nueva desde cero

> **Reglas de oro** (de lo que nos pasó en clase):
>
> 1. Los comandos de la EC2 van **dentro de la EC2**, después del `ssh`, no en CloudShell.
> 2. Pega **un comando a la vez**. No pegues la salida de la terminal como si fuera comando.
> 3. En el navegador usa la **IP pública o elástica**, nunca la privada (172.31.x.x).
> 4. Si editas `nginx/default.conf`, aplica el cambio con `docker compose up -d --force-recreate nginx`, no con `reload`.

## 1. Subir el código a GitHub

Crea el repo vacío `ruta-viva` en GitHub (sin README). En tu computadora, dentro de la carpeta `ruta-viva` (ya tiene `git init`, las ramas `main`, `develop` y `test` y los commits hechos):

```
git remote add origin https://github.com/TU_USUARIO/ruta-viva.git
git push -u origin main
git push -u origin develop
git push -u origin test
```

Antes de subir, revisa que `.env` **no** aparezca en `git status`.

Flujo de ramas: trabajas en `develop` → cuando algo está listo lo mezclas a `test` (Jenkins despliega) → cuando se aprueba lo mezclas a `main`.

> Los commits van con tu nombre solamente, sin líneas `Co-Authored-By`.

## 2. Crear la instancia (Notion → "EC2 en AWS")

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

Dale **Guardar reglas**. Los puertos de la app (8090, 8091), MySQL (3306) y Redis (6379) **no** se abren: solo nginx habla con ellos.

## 3. IP elástica y DuckDNS

1. En EC2, ve a **Direcciones IP elásticas**.
   - Si quieres conservar el dominio de antes, selecciona la IP elástica vieja y usa **Disociar**. Después usa **Asociar** con la instancia nueva.
   - Si no, usa **Asignar** para crear una nueva y luego **Asociar** con la instancia nueva.
2. En [duckdns.org](https://www.duckdns.org), escribe la IP elástica en tu subdominio y dale **update ip**. Debe salir *success*.

## 4. Conectarse e instalar todo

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

## 5. Configurar Jenkins (Notion → "Instalación de Jenkins")

1. Abre `http://TU_IP_ELASTICA:8080`. Para desbloquearlo, en la EC2 corre `sudo cat /var/lib/jenkins/secrets/initialAdminPassword` y pega la contraseña.
2. Elige **Install suggested plugins**.
3. Crea tu usuario administrador con tu correo real. **No desactives la seguridad.**
4. En *Instance Configuration* deja la URL con tu IP o dominio: `http://TU_IP_ELASTICA:8080/` → **Save and finish** → **Start using Jenkins**.
5. Engrane ⚙️ → **Plugins → Available plugins** → busca e instala **GitHub Integration** (webhooks de GitHub).
6. Engrane ⚙️ → **Credentials → (global) → Add credentials** y crea dos:

   | ID | Tipo | Contenido |
   | --- | --- | --- |
   | `1` | Username with password | Usuario de GitHub + token clásico con scope `repo` |
   | `ruta-env` | Secret file | Tu `.env` (cópialo de `.env.example` y cambia la contraseña) |

7. **Nuevo Item → `ruta-viva` → Pipeline**:
   - Triggers: ✅ **GitHub hook trigger for GITScm polling**
   - Definition: *Pipeline script from SCM* · SCM: Git
   - Repository URL: `https://github.com/TU_USUARIO/ruta-viva.git` · Credentials: `1`
   - Branch: `*/test` · Script Path: `Jenkinsfile`
8. Webhook en GitHub: repo → **Settings → Webhooks → Add webhook**:
   - Payload URL: `http://TU_IP_ELASTICA:8080/github-webhook/` (con la `/` final)
   - Content type: `application/json` · Evento: *Just the push event*
   - Debe salir una palomita verde ✅ en *Recent Deliveries*.
9. **Construir ahora**. El primer build tarda 5–10 min (descarga Maven y npm). La etapa **Verificar** debe terminar con `API arriba`.

Para comprobarlo en la EC2:

```
docker ps
curl http://localhost:8091/api/health
```

## 6. HTTPS (nginx + certbot)

Dentro de la EC2:

```
mkdir -p ~/environment
cp -r ~/ruta-viva/infra/* ~/environment/
cd ~/environment
cp nginx/default.http.conf nginx/default.conf
nano nginx/default.conf
```

Cambia `TU_DOMINIO` por tu subdominio (ej. `angelocampo`). Guarda con `Ctrl+O`, Enter y `Ctrl+X`.

Levanta nginx y prueba:

```
docker compose up -d nginx
curl http://TU_DOMINIO.duckdns.org
```

Debe responder `Servidor HTTP funcionando`. Ahora saca el certificado:

```
docker compose run --rm --entrypoint certbot certbot certonly --webroot -w /var/www/certbot -d TU_DOMINIO.duckdns.org --email TU_CORREO@utez.edu.mx --agree-tos --no-eff-email
```

Debe decir `Successfully received certificate`. Ahora cambia a la configuración final:

```
cp nginx/default.https.conf nginx/default.conf
sed -i 's/TU_DOMINIO/angelocampo/g' nginx/default.conf
```

En el `sed`, cambia `angelocampo` por tu subdominio. Luego aplica, prueba y deja certbot corriendo:

```
docker compose up -d --force-recreate nginx
docker exec nginx nginx -t
docker compose up -d certbot
docker compose run --rm --entrypoint certbot certbot renew --dry-run
```

Debe salir `test is successful` y `all simulated renewals succeeded`.

## 7. Probar la app

Abre `https://TU_DOMINIO.duckdns.org`:

- Deben aparecer el candado y las 3 rutas.
- En el panel, **+ Simular unidad** pone una unidad moviéndose sobre la ruta. Sirve para la demo si no hay GPS dentro del salón.
- Desde el celular, **Voy en esta ruta** comparte tu ubicación real cada 5 s. Esto requiere HTTPS.
- Toca una parada para ver el tiempo estimado.
- **Va llena / No pasó / Desvío** crea un reporte que los demás ven al instante.

Para la demo de CI/CD:

1. Cambia un texto del front.
2. Haz `git push` a `test`.
3. Muestra el pipeline en Jenkins hasta que salga en verde.
4. Recarga la página para que se vea el cambio.

## 8. Desarrollo local (opcional)

```
# Terminal 1: MySQL y Redis
docker run -d --name dev-mysql -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=ruta_viva -p 3306:3306 mysql:8.0
docker run -d --name dev-redis -p 6379:6379 redis:7-alpine

# Terminal 2: API (usa localhost/root por defecto)
cd servicio
mvn spring-boot:run

# Terminal 3: front (Vite manda /api y /ws al 8080)
cd cliente
npm install
npm run dev
```

## Problemas comunes

| Síntoma | Causa | Solución |
| --- | --- | --- |
| `System has not been booted with systemd` | Estás en CloudShell | Entra primero con `ssh` |
| `permission denied ... docker.sock` en Jenkins | Jenkins no está en el grupo docker | `sudo usermod -aG docker jenkins` y luego `sudo systemctl restart jenkins` |
| `docker: permission denied` como ubuntu | No volviste a entrar después del script | `exit` y luego `ssh` de nuevo |
| `nginx -t` falla en una línea que ya no existe | El contenedor ve el archivo viejo | `docker compose up -d --force-recreate nginx` |
| certbot: `Read-only file system` | Volúmenes de certbot con `:ro` | Quita `:ro` solo en el servicio certbot |
| `REMOTE HOST IDENTIFICATION HAS CHANGED` | Misma IP, instancia nueva | `ssh-keygen -R TU_IP_ELASTICA` |
| El botón "Voy en esta ruta" no hace nada | Abriste por http o por IP | Usa `https://TU_DOMINIO.duckdns.org` |
| Build de Jenkins muy lento o se cae | Poca RAM | Revisa `free -h`; el script crea 2 GB de swap |
| Webhook en GitHub con ❌ | Puerto 8080 cerrado o falta la `/` final | Revisa el Security Group y la URL `.../github-webhook/` |
| La API no conecta a MySQL | Usaste `localhost` en el `.env` | `ENV_DB_HOST=database` (alias de red, como en clase) |

## Datos de ejemplo

Al arrancar con la base vacía, `DataLoader` crea 3 rutas: Centro–Buenavista, Centro–Jiutepec y Centro–Temixco. Sus trazos son **aproximados**, solo para probar.

Para poner los trazos reales:

1. Dibuja cada ruta en [geojson.io](https://geojson.io).
2. Copia las coordenadas a `servicio/src/main/java/mx/utez/rutaviva/config/DataLoader.java`. Ojo: geojson usa el orden `[lng, lat]`, y el `DataLoader` espera `{lat, lng}`.
3. Para que vuelva a cargar, borra las tablas o el volumen `ruta_ruta-db-data`.
