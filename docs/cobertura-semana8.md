# Informe técnico — Semana 8: aseguramiento de la calidad (ISY2202)

**Actividad:** "Asegurando la calidad de aplicación web" — cobertura de pruebas unitarias ≥ 90 % en frontend y backend.
**Estudiantes / Carrera / Profesor / Fecha:** *[completar según el formato de respuesta]*

> Este informe cubre los puntos 4, 5, 6 y 7 de la pauta: medición inicial, desarrollo de pruebas,
> medición final y validación de que todas las pruebas se ejecutan correctamente.
> El enlace a la máquina virtual y el video de Teams quedan fuera de este documento (ver §8).

---

## 1. Cambios de esta semana respecto de la Semana 7

La pauta de la Semana 8 exige en el backend Spring Data JPA y una API de login que retorna un token JWT,
que la versión de la Semana 7 no tenía (usaba JDBC y login por sesión). Antes de medir cobertura se migró:

| Aspecto | Semana 7 | Semana 8 |
|---|---|---|
| Persistencia | `JdbcTemplate` + SQL construido a mano | Spring Data JPA: entidad `Evento`, `EventoRepositorio extends JpaRepository`, consultas JPQL parametrizadas |
| Login API | Inexistente (solo formulario web con sesión) | `POST /api/login` → `{ token, tokenType: "Bearer", username, roles }`, JWT HS256 |
| Acceso a la API | — | `GET /api/eventos` pública (misma búsqueda de la home); `GET /api/eventos/{slug}` privada, exige `Authorization: Bearer <JWT>` |
| Seguridad web | Formulario + sesión + CSRF (se mantiene) | Sin cambios funcionales; la cadena API es separada, sin sesión (stateless) y sin CSRF |
| Usuarios | 3 demo en memoria, BCrypt | Sin cambios (mismos 3 usuarios, para no romper semanas previas) |

El secreto JWT se inyecta por configuración (`JWT_SECRET`, mínimo 32 caracteres, validado al arrancar) y el algoritmo de firma está fijado explícitamente a HS256 en el código (JJWT)
> elegiría HS384 con secretos de 48+ bytes si no se fijara; hay un test del header `alg` que lo verifica para secretos cortos y largos.
el valor por defecto del repositorio es **solo para desarrollo local**.

## 2. Herramienta de medición

**JaCoCo** (plugin `jacoco-maven-plugin` de Maven, agregado al `pom.xml`), con `prepare-agent` y reporte
en la fase `test`. Genera `target/site/jacoco/index.html`, `jacoco.xml` y `jacoco.csv`.

```powershell
mvn.cmd test          # ejecuta las pruebas y genera el reporte de cobertura
# reporte: target/site/jacoco/index.html
```

Única exclusión: `EventosGamerApplication` (la clase de arranque cuyo único método es `main`; no contiene
lógica de negocio). Todas las demás clases, incluidas las nuevas de JWT/JPA, fueron medidas.

## 3. Cobertura inicial (punto 4): pruebas de la Semana 7 sobre el código de la Semana 7

Se midió **antes** de cualquier cambio de código, con los 13 tests de integración existentes:

| Clase (Semana 7) | Líneas | % líneas |
|---|---|---|
| `EventoCatalogo` | 23/23 | 100 % |
| `EventoController` | 10/10 | 100 % |
| `SeguridadConfig` | 14/14 | 100 % |
| `Evento` (record) | 1/1 | 100 % |
| **Total** | **48/48** | **100 % líneas · 98,8 % instrucciones · 83,3 % ramas · 95,7 % métodos** |

Lectura honesta de esta medición:

- Ninguna clase existente estaba bajo el 90 % en líneas: los tests de integración de la Semana 7 ya
  ejecutaban todo el código Java (por eso el módulo "con menor cobertura" no era una clase, sino una
  **rama** puntual: 1 rama de 6 sin cubrir).
- El código que exige esta pauta **no existía** (`JwtServicio`, `JwtFiltroAutenticacion`, `AuthController`,
  `EventoApiController`, `EventoRepositorio`): su cobertura inicial era 0 % por definición y es el trabajo
  de pruebas de esta semana (§4–§5).

## 4. Pruebas desarrolladas (punto 5)

Primero se escribió la suite de contrato HTTP de la API y se observó en RED contra el código de la Semana 7
(9/9 fallaban: 403 por CSRF / 302 al login). Luego se implementó JPA + JWT y se agregó **una clase de test
por cada clase principal**, con pruebas unitarias (Mockito), de repositorio contra BD real y de integración:

| Clase bajo prueba | Clase de test | N.º tests | Qué verifica (métodos representativos) |
|---|---|---|---|
| `Evento` (entidad) | `EventoTests` | 1 | Constructor y los 11 getters; id nulo antes de persistir |
| `EventoCatalogo` | `EventoCatalogoTests` | 4 | Normalización de filtros a patrones `LIKE` (null/blanco/texto), delegación a `recientes`/`populares`/`porSlug` |
| `EventoRepositorio` | `EventoRepositorioTests` | 7 | Búsqueda con/sin filtros combinados, orden por id, `findTop2`, orden editorial fijo, `findBySlug` presente/ausente, persistencia con id autogenerado |
| `EventoController` | `EventoControllerTests` | 4 | Modelo y vista de la home, detalle existente, 404 en detalle inexistente, vista login |
| `EventoApiController` | `EventoApiControllerTests` | 3 | Delegación de filtros, detalle existente, 404 |
| `AuthController` | `AuthControllerTests` | 3 | Login válido emite token parseable con roles, rol sin prefijo `ROLE_`, credenciales malas → 401 |
| `JwtServicio` | `JwtServicioTests` | 8 | Emisión HS256 (subject, roles, expiración), firma manipulada, otro secreto, token expirado, token mal formado/vacío, secreto corto rechazado |
| `JwtFiltroAutenticacion` | `JwtFiltroAutenticacionTests` | 5 | Token válido autentica (usuario y roles), sin header, header no-Bearer, token inválido y token de usuario inexistente no autentican |
| `SeguridadConfig` | `SeguridadConfigTests` | 5 | BCrypt verifica/rechaza claves, los 3 usuarios con roles y claves codificadas, `AuthenticationManager`, filtro JWT deshabilitado como filtro global, entry-point API responde 401 JSON |
| Web completa (frontend) | `EventoWebTests` | 13 | Home pública, cada filtro de búsqueda (combinados incluidos), agenda vacía sin error, detalle protegido, login de los 3 usuarios y rechazo de clave mala, CSP, cookie `SameSite=Lax` en servidor real, escape de XSS en atributos, CSRF obligatorio, rutas no publicadas protegidas por defecto, etiquetas honestas de contenido de muestra |
| API JWT extremo a extremo | `ApiJwtTests` | 9 | Login → JWT con 3 segmentos, login de los 3 usuarios, clave mala → 401 sin token, credenciales ausentes → 400, API pública sin token, API privada sin token → 401, con token → 200, token falso → 401, slug inexistente con token → 404 |
| **Total** | | **62** | |

Definición de "capa frontend" para esta medición: JaCoCo instrumenta bytecode Java; las plantillas
Thymeleaf y el CSS no son bytecode. La cobertura del frontend se midió, por tanto, sobre la capa web Java
(`EventoController`) **más** la verificación del HTML realmente renderizado (los 13 tests de
`EventoWebTests` recorren las plantillas completas vía MockMvc y un servidor Tomcat real). La capa
backend corresponde a catálogo, repositorio, seguridad y JWT.

## 5. Cobertura final (punto 6)

Ejecutando nuevamente `mvn.cmd test` (62 tests, todos en verde; detalle en §6):

| Clase | Líneas cubiertas | % líneas | % instrucciones | % ramas |
|---|---|---|---|---|
| `Evento` | 24/24 | 100 % | 100 % | 100 % |
| `EventoCatalogo` | 10/10 | 100 % | 100 % | 100 % |
| `EventoRepositorio` | interfaz (sin líneas ejecutables; su comportamiento se prueba en `EventoRepositorioTests`) | — | — | — |
| `EventoController` (frontend) | 10/10 | 100 % | 100 % | 100 % |
| `EventoApiController` | 6/6 | 100 % | 100 % | 100 % |
| `AuthController` (+ records) | 16/16 | 100 % | 100 % | 100 % |
| `JwtServicio` | 21/21 | 100 % | 100 % | 100 % |
| `JwtFiltroAutenticacion` | 17/17 | 100 % | 100 % | 100 % |
| `SeguridadConfig` | 34/34 | 100 % | 100 % | 100 % |
| **Total (ambas capas)** | **138/138** | **100 %** | **100 %** | **100 %** |

Métodos y clases también al 100 % (59/59 métodos, 10/10 clases medidas). Se supera el mínimo del 90 %
exigido para cada capa. Las únicas ramas que quedaron fuera en una primera corrida (autoridades sin
prefijo `ROLE_`) se cubrieron con dos casos explícitos en `JwtServicioTests` y `AuthControllerTests`.

## 6. Todas las pruebas funcionan correctamente (punto 7)

```
$ mvn.cmd test
[INFO] Tests run: 62, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

Desglose por clase: `EventoWebTests` 13 · `ApiJwtTests` 9 · `EventoRepositorioTests` 7 ·
`JwtServicioTests` 8 · `JwtFiltroAutenticacionTests` 5 · `SeguridadConfigTests` 5 ·
`EventoCatalogoTests` 4 · `EventoControllerTests` 4 · `EventoApiControllerTests` 3 ·
`AuthControllerTests` 3 · `EventoTests` 1. Reportes detallados en `target/surefire-reports/`;
cobertura en `target/site/jacoco/index.html`.

Durante el desarrollo se detectó y corrigió un defecto latente de las pruebas: dos contextos de test
compartían la misma base H2 en memoria y el segundo fallaba al crear la tabla `eventos` ya existente.
El `schema.sql` de test ahora hace `DROP TABLE IF EXISTS` previo (no afecta a producción).

## 7. Sesgos y aspectos éticos cubiertos por las pruebas

- **Sin sesgo en el acceso:** los 3 usuarios demo (distintos roles) se prueban con el mismo éxito de login
  y el mismo acceso a APIs; ningún test asume un usuario "por defecto" válido para todo.
- **Sin sesgo en la búsqueda:** los filtros se prueban con datos de Chile y Argentina, distintas
  categorías, juegos y niveles de experiencia, verificando inclusiones y exclusiones (un filtro nunca
  devuelve resultados que no cumplen todos los criterios combinados).
- **Honestidad del contenido:** un test verifica que la home etiqueta las selecciones como
  "selección editorial de muestra" y la promoción como "sin patrocinio real"; la selección editorial es
  fija y declarada, no un ranking por métricas inventadas.
- **Seguridad frente al usuario:** escape de HTML ante payloads de XSS, CSP en respuestas, cookie de
  sesión `SameSite=Lax`, CSRF obligatorio en la web, consultas parametrizadas JPA (sin interpolación de
  SQL), tokens falsificados/expirados/de otro secreto rechazados y claves siempre codificadas con BCrypt.
- **Límite declarado:** las pruebas unitarias verifican comportamiento, no prueban la ausencia total de
  sesgos de contenido editorial; por eso la aplicación rotula el contenido de muestra como tal.

## 8. Pendiente fuera de este informe (no afirmado como hecho)

- **Máquina virtual:** la pauta pide `http://[IP]/recetas`; este proyecto usa rutas con sentido
  (`/eventos`), acordado en semanas previas. El stack Docker (`docker compose up --build`) no pudo
  verificarse en la sesión de desarrollo de este informe porque el daemon Docker/WSL no estaba disponible
  en ese entorno; las consultas JPA están verificadas contra H2 en modo MySQL vía la suite completa.
  Antes de entregar el link público, levantar el stack en la VM y repetir: home pública, login web y
  `POST /api/login` + `GET /api/eventos/{slug}` con el token.
- **Video de Teams (3–8 min):** se graba con el equipo; este informe (§3–§7) es la pauta de contenido:
  pruebas desarrolladas, módulos sin cobertura al partir (código JWT/JPA nuevo en 0 % y 1 rama en el
  código previo), cobertura final 100 % y resguardos de sesgo/ética (§7).
- **Comprimido:** incluir este informe junto al código fuente (frontend, backend y `database/eventos.sql`).

## 9. Cómo reproducir la evidencia

```powershell
git checkout feat/semana8-jpa-jwt-cobertura
mvn.cmd test
# cobertura: target/site/jacoco/index.html · tests: target/surefire-reports/
```
