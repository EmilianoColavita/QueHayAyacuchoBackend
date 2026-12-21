# Que hay Ayacucho — Backend

Web cultural de Ayacucho (provincia de Buenos Aires, Argentina). Centraliza qué hay para hacer en la ciudad: eventos, shows, ferias, teatro, deportes, actividades infantiles, gastronomía y noticias culturales. Objetivo: que cualquier vecino entre (mayormente desde el celular) y sepa qué hay hoy, este finde o este mes.

- El contenido lo carga un admin, y también cualquier persona/organizador desde el formulario público "Publicá tu evento". Lo que llega por el formulario queda **PENDIENTE** hasta que un admin lo aprueba.
- **A futuro (NO implementar todavía, pero el modelo debe soportarlo):**
  1. Ingesta automática desde posts de Instagram de cuentas locales (Graph API + LLM que extrae datos) → cola de moderación (`origen = INSTAGRAM`, `origenRef` = id del post).
  2. Eventos destacados pagos (`destacado`, `destacadoHasta`).
  3. Resumen semanal por WhatsApp/newsletter.

## Monorepo

```
que-hay-ayacucho/
├── backend/            ← este proyecto (Spring Boot)
├── frontend/           (Next.js, se trabaja en otra sesión)
└── docs/
(el docker-compose.yml con el Postgres de dev vive en backend/)
```

## Stack

- Java 21, Spring Boot 4.x, Maven (usar `mvnw` / `mvnw.cmd`)
- Spring Web MVC, Spring Data JPA, Validation, Spring Security con JWT (por ahora solo rol ADMIN)
- PostgreSQL + **Flyway para TODAS las migraciones** (`ddl-auto=validate`, nunca `update`)
- springdoc-openapi (Swagger UI)
- Lombok permitido. **DTOs como `record`. Nunca exponer entidades en los controllers.**
- Perfiles `dev` y `prod`. Todo lo sensible por variables de entorno.
- Zona horaria del dominio: `America/Argentina/Buenos_Aires`. Fechas en la API en ISO-8601 **con offset** (`OffsetDateTime`); en la base `timestamptz`.
- Tests: JUnit 5, unitarios en services, al menos un test de integración por controller público con Testcontainers (Postgres).
- Deploy: VPS con Dokploy, Dockerfile multi-stage.
- Desarrollo en Windows (Postgres de dev vía docker-compose en el puerto **5433** del host).

## Estructura: por funcionalidad, no por capa

```
com.quehay
├── evento/        entidad, repository, service, controller, dto/, mapper
├── lugar/
├── categoria/
├── noticia/
├── organizador/
├── moderacion/    (la cola y aprobar/rechazar viven en evento/EventoAdmin*: GET ?estado=PENDIENTE y PATCH /estado)
├── media/         subida de imágenes detrás de StorageService (impl. inicial: disco local / volumen Docker; después S3/R2)
├── auth/
└── common/        errores globales con ProblemDetail, paginación, CORS, slugs, etc.
```

## Modelo de datos

- **Evento**: id, titulo, slug (único), descripcion, fechaInicio, fechaFin (nullable), precio (BigDecimal nullable), gratis (bool), linkEntradas, imagenUrl, estado (`PENDIENTE | PUBLICADO | RECHAZADO`), destacado (bool), destacadoHasta (nullable), origen (`ADMIN | FORMULARIO | INSTAGRAM`), origenRef (nullable), contactoEmail (no público), creadoEn, actualizadoEn. ManyToOne lugar, ManyToOne categoria, ManyToOne organizador (nullable).
- **Lugar**: id, nombre, slug, descripcion, direccion, latitud, longitud, imagenUrl, instagram.
- **Categoria**: id, nombre, slug, icono. Seed (todas las envs): Música, Teatro, Ferias, Deportes, Gastronomía, Otros (V6 creó «Otros», pasó ahí los eventos de Infantil y borró Infantil).
- **Noticia**: id, titulo, slug, resumen, contenido, imagenUrl, publicadaEn, estado.
- **Organizador**: id, nombre, email, telefono, instagram.
- **Usuario**: id, email, passwordHash, rol (`ADMIN`).

## Contrato de API — base `/api/v1`

> El frontend se construye contra esto. **No cambiarlo sin avisar al usuario.**

### Públicos
- `GET /eventos?desde=&hasta=&categoria={slug}&gratis=&destacado=&q=&page=&size=` → Página de `EventoResumen` (solo PUBLICADO, orden `fechaInicio` asc; destacados primero si `destacado=true`)
- `GET /eventos/{slug}` → `EventoDetalle`
- `POST /eventos/propuestas` (multipart: datos + imagen) → crea con estado PENDIENTE y origen FORMULARIO
- `GET /lugares`, `GET /lugares/{slug}` (el detalle incluye próximos eventos)
- `GET /categorias`
- `GET /noticias?page=&size=`, `GET /noticias/{slug}`

### Auth
- `POST /auth/login` → `{ token }`

### Admin (rol ADMIN)
- `GET /admin/eventos?estado=` · `POST /admin/eventos` · `PUT /admin/eventos/{id}` · `PATCH /admin/eventos/{id}/estado` · `PATCH /admin/eventos/{id}/destacado` · `DELETE /admin/eventos/{id}`
- CRUD equivalente para `/admin/lugares`, `/admin/noticias`, `/admin/categorias`
- `POST /admin/media` → `{ url }`

### Formas
- **EventoResumen**: `{ id, slug, titulo, fechaInicio, fechaFin, precio, gratis, imagenUrl, destacado, categoria: {slug, nombre, icono}, lugar: {slug, nombre} }`
- **EventoDetalle**: EventoResumen + `{ descripcion, linkEntradas, lugar: {slug, nombre, direccion, latitud, longitud}, organizador: {nombre, instagram} }`
- **Página**: `{ content: [], page, size, totalElements, totalPages }` (record propio, no serializar `Page` de Spring)
- **Errores**: `ProblemDetail` (RFC 7807)

### Detalles definidos en la etapa 3 (ya implementados)
- `GET /eventos`: `desde`/`hasta` son días `yyyy-MM-dd` (hora de Ayacucho, ambos inclusive). Nunca devuelve eventos ya terminados (`coalesce(fechaFin, fechaInicio) >= ahora`); un evento de varios días aparece mientras dure. `destacado=true` **filtra** solo destacados vigentes (`destacado && (destacadoHasta null o futuro)`), `false` solo no destacados. `q` busca en título y descripción ignorando tildes y mayúsculas. `page` base 0, `size` 1–100 (default 20).
- `lugar` y `organizador` del evento pueden ser `null`. `EventoDetalle.lugar` incluye además `googleMapsUrl`.
- `GET /lugares` → `LugarResumen[]` `{ id, slug, nombre, direccion, latitud, longitud, imagenUrl, googleMapsUrl }`, solo lugares con al menos un evento PUBLICADO, por nombre. `GET /lugares/{slug}` → `LugarResumen` + `{ descripcion, instagram, proximosEventos: EventoResumen[] (máx. 20) }`.
- `GET /categorias` → `{ id, slug, nombre, icono }[]` en orden del seed (por id). `icono` = nombre de ícono de lucide.
- `GET /noticias` (default size 10) → Página de `{ id, slug, titulo, resumen, imagenUrl, publicadaEn }`, solo PUBLICADO con `publicadaEn <= ahora`, más nuevas primero. Detalle agrega `contenido`.
- Errores de validación: ProblemDetail con propiedad extra `errores: { campo: mensaje }`.
- Lugares desde Google Maps: `lugar.google_place_id` (único) + `google_maps_url`. La propuesta (etapa 4) recibirá los datos del Place elegido en el front; se reutiliza el lugar si ya existe ese place id.

### Ajustes pedidos por el frontend (V4, ya implementados)
- **Regla de días**: un evento de hasta 24 h pertenece solo al día de `fechaInicio` (la peña de 21 a 01 es del jueves). Uno de más de 24 h (columna generada `multi_dia`) aparece en todos los días que abarca.
- **`horaAConfirmar`** (bool) en `EventoResumen` y `EventoDetalle`. Al crear o editar con hora a confirmar, guardar `fechaInicio` = 00:00 y `fechaFin` = 23:59 de ese día (si no, el evento "termina" a las 00:00 y desaparece). Implementarlo en el alta (etapas 4 y 5).
- **`cantidadProximosEventos`** en `LugarResumen` y `LugarDetalle`.
- **`GET /sitemap`** → `{ eventos, lugares, noticias }`, cada uno `[{ slug, actualizadoEn }]`. Eventos incluye los pasados. `lugar` y `noticia` tienen `actualizado_en`.
- `GET /eventos/{slug}` de un evento pasado responde 200 (SEO). El front muestra "ya pasó".
- **Instagram**: siempre se guarda y devuelve el usuario solo, sin `@` ni URL. Al escribir (etapas 4 y 5) normalizar `@usuario` o `https://instagram.com/usuario/` a `usuario`.
- **Imágenes**: `imagenUrl` siempre es una URL absoluta. Medida recomendada 1200×630 (1.91:1); JPG, PNG o WebP, hasta 5MB.
- El front llama a la API solo desde el servidor de Next (`API_URL`). Si las propuestas pasan por el servidor de Next, este debe reenviar la IP real del cliente en `X-Forwarded-For` (para el límite por IP).

### Propuestas e imágenes (etapa 4, ya implementado)
- `POST /eventos/propuestas`: multipart con `datos` (application/json, `PropuestaEvento`) e `imagen` (opcional). Responde 201 `{ id, titulo, estado, imagenUrl, mensaje }` (sin slug ni `contactoEmail`). Crea el evento `PENDIENTE` / `FORMULARIO`; `estado`, `destacado`, `origen` e `imagenUrl` que mande el cliente se ignoran.
- `datos`: `titulo`, `fechaInicio` y `categoria` (slug) y `contactoEmail` obligatorios; opcionales `descripcion`, `fechaFin`, `horaAConfirmar`, `precio` (se descarta si `gratis`), `gratis`, `linkEntradas` (http/https), `lugar: { googlePlaceId, nombre, direccion, latitud, longitud, googleMapsUrl }`, `organizador: { nombre, instagram }`. No se aceptan eventos ya terminados.
- Imagen: JPG/PNG/WebP detectado por contenido (magic bytes), máx. 5 MB (413 si se pasa). Se guarda con nombre UUID detrás de `StorageService` (`AlmacenamientoLocal`, carpeta `MEDIA_DIR`) y se sirve en `/media/**` con cache inmutable; `imagenUrl` = `MEDIA_PUBLIC_URL` + clave. Si la transacción falla, el archivo se borra.
- Lugar: se reutiliza si existe el `googlePlaceId` (sin pisar sus datos); si no, se crea.
- Organizador (`OrganizadorService.obtenerOCrear`): se reutiliza uno existente 1) por Instagram normalizado o, si no hay o no coincide, 2) por email (`contactoEmail` en minúsculas y sin espacios) **y** nombre normalizado (minúsculas, sin acentos, espacios colapsados); 3) si no, se crea con ese email. Al reutilizar **no** se modifican sus datos (la propuesta es anónima). Índices `lower(instagram)` y `lower(email)` (V5).
- Límite: 5 propuestas **aceptadas** por hora por IP (`app.propuestas.*`), en memoria; 429 con `Retry-After`. IP resuelta por Tomcat (`forward-headers-strategy: native`) confiando en `X-Forwarded-For` solo desde proxies internos.
- Errores de imagen y de reglas de negocio usan `errores: { campo: mensaje }` (`imagen`, `categoria`, `fechaInicio`, `fechaFin`, `organizador.instagram`, …).

### Auth, admin y moderación (etapa 5, ya implementado)
- `POST /auth/login` `{ email, password }` → `{ token }` (JWT HS256 con Nimbus/`spring-boot-starter-security-oauth2-resource-server`; `sub` = email, claim `rol`, `iss` = `que-hay-ayacucho`, vence a las 8 h). Credenciales malas → 401 (mismo mensaje si el email no existe). 10 intentos fallidos por IP en 15 min → 429 con `Retry-After` (`app.login.*`, en memoria).
- `/api/v1/admin/**` exige `Authorization: Bearer <token>` con rol ADMIN: sin token o token inválido/vencido → 401, otro rol → 403, ambos ProblemDetail. El token **solo se lee en `/admin`**: en las rutas públicas un header `Authorization` roto se ignora.
- Secretos por env: `JWT_SECRET` (≥ 32 caracteres; obligatoria en `prod`, en dev/tests se genera al azar si falta), `ADMIN_EMAIL` + `ADMIN_PASSWORD` (≥ 12): al arrancar se crea el admin o se le actualiza la contraseña (`AdminInicial`, guarda hash BCrypt). Sin esas variables no hay admin.
- **Eventos** (`EventoAdminController`): `GET /admin/eventos?estado=&page=&size=` → Página de `EventoAdmin` (todos los campos, incluido `contactoEmail`, `origen`, `destacadoVigente`, `lugar: {id, slug, nombre}`, `organizador` completo; incluye pasados). Con `estado=PENDIENTE` es la **cola de moderación** (orden `creadoEn` asc); si no, `fechaInicio` desc. `GET /admin/eventos/{id}` (agregado para el formulario de edición). `POST` (JSON `EventoAdminRequest`, 201): origen ADMIN, **nace PUBLICADO** salvo que mande `estado` (P-005, confirmado). `PUT /{id}`: reemplaza los datos editables; el slug, el origen y el destacado no cambian, `estado` null = no cambia. `PATCH /{id}/estado` `{ estado }`: aprobar = PUBLICADO, rechazar = RECHAZADO, PENDIENTE = vuelve a la cola. `PATCH /{id}/destacado` `{ destacado, destacadoHasta }` (futuro o null). `DELETE /{id}` → 204.
- `EventoAdminRequest`: `titulo`, `fechaInicio`, `categoria` (slug) obligatorios; `lugarId` (lugar existente; null = a confirmar), `organizador: { nombre, instagram }` (se reutiliza con `OrganizadorService.obtenerOCrear` usando `contactoEmail`), `horaAConfirmar` (RN-QH-004 vía `RangoFechas`), `precio` descartado si `gratis`. `imagenUrl` tiene que ser de `MEDIA_PUBLIC_URL` (subida con `POST /admin/media`). Admite eventos pasados.
- **Lugares** (`LugarAdminController`): `GET /admin/lugares` → `LugarAdmin[]` (todos, por nombre), `GET/PUT/DELETE /admin/lugares/{id}`, `POST`. Slug fijo al editar; Instagram normalizado; `googlePlaceId` repetido → 409; borrar un lugar con eventos (cualquier estado) → 409.
- **Media**: `POST /admin/media` (multipart `imagen`) → 201 `{ url }`, misma validación que las propuestas, carpeta `admin/`.
- **Noticias** (`NoticiaAdminController`, tarjeta #26): `GET /admin/noticias?estado=&page=&size=` → Página de `NoticiaAdmin` (todos los campos + `estado`, `visible` = hoy aparece en la API pública, `actualizadoEn`; las últimas cargadas primero), `GET/PUT/DELETE /{id}`, `POST` (201, nace PUBLICADO salvo que mande `estado`), `PATCH /{id}/estado` `{ estado }`. Slug fijo al editar; en el `PUT`, `estado` y `publicadaEn` null = no cambian. Si queda PUBLICADA sin `publicadaEn` se le pone ahora; con fecha futura queda programada. `imagenUrl` tiene que ser de `MEDIA_PUBLIC_URL`.
- **Categorías** (`CategoriaAdminController`, tarjeta #26): `GET /admin/categorias` → `CategoriaAdmin[]` `{ id, slug, nombre, icono, cantidadEventos }` en el orden público (por id; las nuevas van al final), `GET/PUT/DELETE /{id}`, `POST` `{ nombre, icono }` (201). `icono` = nombre de lucide en kebab-case (opcional; el front muestra `sparkles` si no lo conoce). Slug fijo al editar; nombre repetido (ignorando tildes y mayúsculas) → 409; borrar una categoría con eventos (cualquier estado) → 409.

## Convenciones

- Slugs generados automáticamente desde el título (sin tildes, minúsculas, guiones), únicos: si existe se agrega sufijo `-2`, `-3`, …
- Validaciones con Bean Validation; **mensajes de error en español**.
- CORS habilitado para `http://localhost:3000` en dev (orígenes configurables por env en prod).
- Datos de prueba **solo en perfil dev**: ~12 eventos entre hoy y las próximas 4 semanas, 4 lugares (Teatro Español, Bar La Estación, Centro Cultural Municipal, Plaza San Martín) y 3 noticias.
- Código, entidades y endpoints en español (dominio), sin tildes en identificadores.

## Forma de trabajo

El usuario prefiere ir **paso a paso**: implementar UNA etapa por vez, explicar brevemente qué se hizo y cómo probarlo, y esperar confirmación antes de seguir.

Etapas:
1. Proyecto, docker-compose (en backend/) con Postgres, perfiles y Flyway.
2. Entidades + migraciones + seed de dev.
3. Endpoints públicos de lectura + Swagger + tests.
4. Formulario de propuestas + subida de imágenes.
5. Auth JWT + endpoints admin + moderación.
6. Dockerfile para producción.
