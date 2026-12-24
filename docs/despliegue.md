# Despliegue y beta

## Backend en un servidor (Docker)

Requisitos: Docker con el plugin `compose` y, para HTTPS real, un dominio que apunte al servidor con los puertos 80 y 443 abiertos.

```bash
cp docker/env.example .env      # rellenar DB_PASSWORD, BODEGA_JWT_SECRET, BODEGA_ADMIN_PASSWORD y BODEGA_DOMINIO
docker compose up -d --build
```

`compose.yaml` levanta cuatro servicios:

- `db`: PostgreSQL 17 con los datos en el volumen `db-data`.
- `app`: la imagen del `Dockerfile` (frontend Angular dentro del jar, perfil `prod`). No publica puerto; su healthcheck es `/actuator/health`.
- `caddy`: HTTPS automático. Con un dominio público pide el certificado a Let's Encrypt; con `localhost` usa una CA local y el navegador avisa.
- `backup`: `pg_dump` diario comprimido en `./backups`, conservando `BACKUP_DIAS` días (14 por defecto).

`BODEGA_ADMIN_USERNAME` y `BODEGA_ADMIN_PASSWORD` crean el administrador en el primer arranque; después cambia su contraseña en Mi cuenta y da de alta al resto en Usuarios (rol Operario para quien solo recibe materiales).

La web queda en `https://<dominio>/` y la API en `https://<dominio>/api`, que es la URL que hay que poner en la app.

Restaurar una copia:

```bash
gunzip -c backups/bodega-AAAAMMDD-HHMMSS.sql.gz | docker compose exec -T db psql -U bodega -d bodega
```

Detrás de un proxy que inspecciona TLS, pon en `.env` la ruta de su CA (`BODEGA_CA_FILE`) para que npm y Maven puedan descargar al construir la imagen.

En el Mac de desarrollo con Colima: `docker --context colima buildx build --load -t bodega .` construye la imagen. Para `docker compose` hace falta el plugin (`brew install docker-compose`). Colima solo comparte `$HOME` con su VM: los bind mounts (`./backups`, `Caddyfile`) deben estar dentro de `$HOME`.

## Render y Neon

Alternativa sin servidor propio: la aplicación en Render, construida con el mismo `Dockerfile`, y PostgreSQL en Neon. `render.yaml` describe el servicio (Blueprint), así que en Render no hay que configurar nada a mano salvo los secretos. Compose, Caddy y el servicio de backups no se usan: Render da el HTTPS y Neon guarda el historial de la base de datos.

1. En Neon, crea un proyecto y una base de datos. En Connect, desactiva *Connection pooling* para obtener el host directo (sin `-pooler`): Flyway y Hikari van mejor sin PgBouncer delante.
2. Convierte la URI que da Neon (`postgresql://usuario:contraseña@host/base?sslmode=require`) al formato JDBC, con el usuario y la contraseña aparte:
   - `DB_URL`: `jdbc:postgresql://host/base?sslmode=require`
   - `DB_USERNAME`: `usuario`
   - `DB_PASSWORD`: `contraseña`
3. En Render: New > Blueprint > este repositorio. Pide `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` y `BODEGA_ADMIN_PASSWORD`. `BODEGA_JWT_SECRET` lo genera Render.
4. El primer despliegue construye la imagen, Flyway crea el esquema en Neon y se crea el administrador. Después puedes borrar `BODEGA_ADMIN_PASSWORD` en Render.

La web queda en `https://<servicio>.onrender.com/` y la API en `https://<servicio>.onrender.com/api`, que es la URL que hay que poner en la app (`npm run beta:android -- --api-url ...`).

Despliega la rama `main` en cada push (`branch` y `autoDeploy` en `render.yaml`). Notas del plan gratuito: Render da 512 MB de memoria y duerme el servicio tras 15 minutos sin tráfico (la primera petición espera el arranque de Spring, unos 30–60 s). Neon también suspende la base inactiva y la reanuda en la primera conexión, y limita las conexiones (por eso el pool es de 5, `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE`).

## Beta de Android

### Una vez

1. Crear el keystore de release y guardarlo, con su contraseña, fuera del repositorio. Si se pierde, no se pueden publicar actualizaciones.

   ```bash
   keytool -genkey -v -keystore bodega-release.jks -alias bodega -keyalg RSA -keysize 2048 -validity 10000
   ```

2. Copiar `frontend/android/keystore.properties.example` como `keystore.properties` y rellenarlo (está en `.gitignore`).

### Cada beta

```bash
cd frontend
npm run beta:android -- --api-url https://<dominio>/api
```

El APK firmado queda en `frontend/dist/beta/bodega-<versión>-beta.<n>.apk`. Con `--aab` genera el bundle para Google Play. La URL se aplica solo durante el build: `src/environments/api-movil.json` vuelve a su valor al terminar.

- `versionCode` es el número de commits (o `BODEGA_VERSION_CODE`), así que cada beta sobre un commit nuevo se instala encima de la anterior.
- `versionName` es la versión de `package.json` más `-beta.<n>`.
- Gradle necesita JDK 21 y `ANDROID_HOME`.

### Desde GitHub Actions

Cada push a `develop` o `main` ejecuta `.github/workflows/ci.yml`: tests del backend y del frontend, construcción de la imagen Docker y la beta de Android, que queda como artefacto `bodega-beta-android` del run durante 30 días. Para que salga firmada y apuntando al servidor, configura en el repositorio (Settings > Secrets and variables > Actions):

| Tipo | Nombre | Valor |
|------|--------|-------|
| Variable | `BODEGA_API_URL` | `https://<dominio>/api` |
| Secreto | `BODEGA_KEYSTORE_BASE64` | `base64 -i bodega-release.jks` |
| Secreto | `BODEGA_KEYSTORE_PASSWORD` | contraseña del keystore |
| Secreto | `BODEGA_KEY_ALIAS` | `bodega` |
| Secreto | `BODEGA_KEY_PASSWORD` | contraseña de la clave |

### Repartirla

- **APK directo**: enviar el fichero; el probador permite instalar apps de origen desconocido.
- **Firebase App Distribution**: invitaciones por correo y aviso de versiones nuevas. Requiere un proyecto de Firebase.
- **Google Play, prueba interna**: cuenta de desarrollador y el `.aab` (`--aab`).
