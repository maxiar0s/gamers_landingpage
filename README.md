# GG Comunidad — eventos gamer

Aplicación web en español para descubrir festivales, torneos y encuentros gamer. Spring Boot renderiza páginas Thymeleaf y consulta el catálogo desde MySQL con Spring Data JPA. La búsqueda pública y sus cinco filtros, las selecciones editoriales y las fichas protegidas leen de la tabla `eventos`. Además expone una API REST con login JWT (ver «API REST con JWT»).

## Levantar con Docker Compose

Requisitos: Docker Engine/Desktop con Compose v2.

Desde la raíz del proyecto:

```sh
docker compose up --build
```

El frontend Nginx escucha en todas las interfaces de WSL por defecto y reenvía las solicitudes al backend Spring. Abre <http://localhost:8080/eventos>; si Windows no redirige localhost hacia WSL, ejecuta `hostname -I` en Ubuntu y abre `http://<IP-de-WSL>:8080/eventos` desde Windows. La IP puede cambiar al reiniciar WSL. Esta configuración puede exponer el sitio a otras redes alcanzables: úsala solo en un entorno de confianza y no publiques las credenciales de demostración. Para limitarlo nuevamente a WSL, ejecuta `FRONTEND_BIND_ADDRESS=127.0.0.1 docker compose up -d`. Para cambiar el puerto, define `FRONTEND_PORT`, por ejemplo `FRONTEND_PORT=8081 docker compose up -d`.

| Servicio | Función | Exposición |
| --- | --- | --- |
| `frontend` | Nginx como proxy inverso hacia Spring | Todas las interfaces de WSL, puerto `8080` por defecto; configurable con `FRONTEND_BIND_ADDRESS` |
| `backend` | Aplicación Spring Boot/Thymeleaf, compilada con Java 17 y Maven | Solo red interna de Compose |
| `database` | MySQL 8.0; ejecuta `database/eventos.sql` al inicializar una base vacía | Solo red interna de datos |

Compose conserva el volumen persistente `mysql_data`; no borres ni reinicialices el volumen para aplicar la integración. `database/eventos.sql` se ejecuta solo al inicializar un directorio de datos vacío. Si la base existente ya tiene `comunidad_gamer.eventos`, la aplicación la lee directamente y mantiene sus filas. No se expone ningún puerto de MySQL: solo el backend accede a la red privada de datos.

Spring recibe `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER` y `DB_PASSWORD` desde Compose. El usuario de aplicación `eventos_dev` es distinto de root y está limitado a la base configurada por MySQL. `MYSQL_PASSWORD` debe coincidir con la contraseña de ese usuario en la base persistente. En una instalación nueva, Compose permite configurar `MYSQL_PASSWORD` y `MYSQL_ROOT_PASSWORD` en el entorno; los valores predeterminados son únicamente de desarrollo local y no aptos para producción. Un volumen ya inicializado conserva las cuentas existentes: cambiar variables no rota sus contraseñas. No publiques contraseñas ni las incluyas en logs. No expongas los puertos privados de backend o base de datos.

Para revisar la configuración efectiva sin iniciar contenedores:

```sh
docker compose config
```

## Ejecución local sin Docker

Requisitos: Java 17 y Maven 3.8+.

```powershell
mvn.cmd spring-boot:run
```

Abre <http://localhost:8080/eventos>. Para ejecutar las pruebas automatizadas:

```powershell
mvn.cmd test
```

## Usuarios de demostración

| Usuario | Contraseña | Perfil |
| --- | --- | --- |
| `player` | `pixel123` | Gamer |
| `organizador` | `arena123` | Gamer y organizador |
| `invitado` | `retro123` | Gamer |

Las cuentas se guardan en la tabla `usuarios` (con sus roles en `usuario_roles`) y se crean al iniciar la aplicación si no existen; cada contraseña se codifica con BCrypt. La propiedad `app.demo.usuarios=false` desactiva esa creación. Estas credenciales públicas son únicamente para uso local de demostración: no deben reutilizarse en un entorno real.

## API REST con JWT

- `POST /api/login` (pública): recibe `{"username":"player","password":"pixel123"}` y devuelve `{"token":"...","tokenType":"Bearer","username":"player","roles":["GAMER"],"refreshToken":"..."}`. Credenciales inválidas → `401`; cuerpo vacío o sin campos → `400`.
- `POST /api/refresh` (pública): recibe `{"refreshToken":"..."}`; rota el refresh (revoca el usado y emite otro de la misma familia) y devuelve un access token nuevo y otro refresh token con el mismo formato del login. Un refresh expirado, inexistente o revocado → `401` JSON. Reutilizar un refresh ya rotado se trata como posible robo: se revoca toda la familia y se responde `401` JSON.
- `POST /api/logout` (privada): exige header `Authorization: Bearer <token>`; revoca los refresh activos del usuario autenticado y responde `204`.
- `GET /api/eventos` (pública): mismo catálogo y filtros que la home (`q`, `categoria`, `juego`, `pais`, `experiencia`); responde JSON con los eventos.
- `GET /api/eventos/{slug}` (privada): exige header `Authorization: Bearer <token>`; sin token o con token inválido → `401` JSON; slug inexistente → `404`.

El access token es un JWT HS256 de vida corta (15 minutos por defecto: `app.jwt.expiration-ms`, variable `JWT_EXPIRATION_MS`, valor `900000`) con los claims `jti` (identificador único), `iss` (`gg-comunidad`) y `aud` (`gg-comunidad-api`), que se validan al parsear; un token expirado, con firma alterada, emisor/audiencia incorrectos o sin `jti` se rechaza. El refresh token es opaco y de vida larga (7 días por defecto: `app.jwt.refresh-expiration-ms`, variable `JWT_REFRESH_EXPIRATION_MS`, valor `604800000`); se guarda únicamente como hash SHA-256 en la tabla `refresh_tokens` (nunca en claro) junto con su `jti`, familia UUID, vencimiento y estado de revocación. Cada refresh sirve una sola vez: la rotación invalida el anterior y el reuso revoca la familia completa para mitigar el robo o secuestro de tokens. Todo se firma con el secreto de configuración `app.jwt.secret` (variable de entorno `JWT_SECRET`, mínimo 32 caracteres; sin comillas). El valor por defecto del repositorio es solo para desarrollo local: define un `JWT_SECRET` propio en cualquier despliegue público. La API no usa sesión ni CSRF (autenticación stateless por header); la web Thymeleaf mantiene su login por formulario con sesión y CSRF, y las fichas web siguen protegidas como antes. La cookie de sesión web usa `SameSite=Lax`; define `COOKIE_SECURE=true` cuando el sitio se sirva por HTTPS.

## Catálogo y datos

La tabla `comunidad_gamer.eventos` alimenta la agenda pública, búsqueda y detalle. Las tablas `empresas`, `marcas`, `marca_secciones` y `marca_eventos` guardan las empresas registradas, sus marcas, las secciones del sitio donde se publican (`INICIO`, `EVENTO`, `PERFIL`) y los eventos en los que participan. La tabla `refresh_tokens` almacena los refresh tokens hasheados (SHA-256), su familia, vencimiento y revocación para la rotación de sesiones de la API. Las consultas de búsqueda usan parámetros JPA/JPQL ligados por el repositorio; valores como `q`, categoría, juego, país y experiencia no se interpolan en SQL. Si la tabla está vacía, la agenda y las selecciones editoriales aparecen vacías sin fallar; una ficha inexistente devuelve 404.

`database/eventos.sql` crea la tabla e inserta/actualiza cuatro filas solo en la inicialización de un volumen nuevo. Para una base existente, conserva la tabla y sus registros: revisa/aplica cambios de esquema de forma controlada si fueran necesarios, sin restablecer el volumen. Las pruebas automatizadas usan una base H2 aislada en modo compatible con MySQL y no escriben en la base de Compose.

## Rutas

- `GET /` y `GET /eventos`: agenda pública. Filtros: `q`, `categoria`, `juego`, `pais`, `experiencia`.
- `GET /eventos/nuevo` y `POST /eventos/nuevo`: creación de eventos para usuarios autenticados. Valida los detalles del evento y guarda la fotografía opcional (PNG, JPG o WebP, hasta 5 MB) con nombre UUID bajo `app.media.dir` (variable `APP_MEDIA_DIR`, por defecto `./uploads`), publicada de forma pública en `/media/**`.
- `GET /eventos/{slug}/editar` y `POST /eventos/{slug}/editar`: edición de un evento reservada a su creador o a un usuario con rol `ADMIN`. Reutiliza la validación del formulario de creación, conserva el slug y el creador, permite reemplazar la fotografía opcional y redirige a la ficha con un mensaje flash de éxito; el enlace «Editar» solo aparece en la ficha para quien tiene permiso.
- `GET /eventos/{slug}`: ficha detallada protegida por autenticación.
- `GET /login`: acceso de usuario; Spring Security gestiona autenticación y tokens CSRF.
- `GET /registro` y `POST /registro`: registro público (nombre de usuario, correo, contraseña). La clave se guarda codificada con BCrypt y la cuenta recibe el rol `GAMER`.
- `GET /perfil` y `POST /perfil`: perfil del usuario autenticado con avatar, juegos de interés y preferencias de notificación.
- `GET /empresa/registro` y `POST /empresa/registro`: registro de una empresa para un usuario autenticado. Crea la empresa asociada a la cuenta y agrega el rol `EMPRESA`; si la cuenta ya tiene empresa redirige a `/empresa` sin duplicarla.
- `GET /empresa`: panel de la empresa autenticada con sus datos y sus marcas.
- `GET /empresa/marcas` y `POST /empresa/marcas`: creación de marcas indicando nombre, descripción, logo, secciones del sitio (`INICIO`, `EVENTO`, `PERFIL`) y eventos en los que estará presente.
- `GET /empresa/marcas/{id}/editar` y `POST /empresa/marcas/{id}/editar`: edición de una marca de la propia empresa; intentar editar la marca de otra empresa responde `403`.

Roles y visibilidad: `/empresa/**` exige el rol `EMPRESA` (el formulario `/empresa/registro` solo requiere una sesión autenticada para poder solicitar el rol); además de esa regla de rol, la edición de marcas valida que la marca pertenezca a la empresa del usuario. La portada muestra las marcas con sección `INICIO` (o un aviso neutro si no hay ninguna) y la ficha de cada evento muestra las marcas con sección `EVENTO` asignadas a ese evento.

Las fechas y ubicaciones son contenido de muestra; confirma los datos con cada organización.
