# Que hay Ayacucho

Agenda cultural de **Ayacucho** (provincia de Buenos Aires, Argentina). Reúne en un solo lugar todo lo que hay para hacer en la ciudad: eventos, shows, ferias, teatro, deportes, actividades infantiles, gastronomía y noticias culturales.

La idea es simple: que cualquier vecino entre y sepa **qué hay hoy, este finde o este mes**.

![Mockup de la home](docs/mockup-home.png)

---

## Índice

1. [Contexto del producto](#contexto-del-producto)
2. [Arquitectura](#arquitectura)
3. [Requisitos](#requisitos)
4. [Puesta en marcha](#puesta-en-marcha)
5. [Variables de entorno](#variables-de-entorno)
6. [Estructura del repositorio](#estructura-del-repositorio)
7. [Contrato de la API](#contrato-de-la-api)
8. [Convenciones](#convenciones)
9. [Cosas que conviene saber (gotchas)](#cosas-que-conviene-saber-gotchas)
10. [Estado y roadmap](#estado-y-roadmap)
11. [Cómo colaborar](#cómo-colaborar)

---

## Contexto del producto

| | |
| --- | --- |
| **Público** | Vecinos de Ayacucho. **Mobile-first**: la mayoría entra desde el celular, muchas veces por un link compartido en WhatsApp. |
| **SEO** | Prioridad alta. Cada evento tiene que posicionar en Google (por ejemplo, "qué hacer en Ayacucho este sábado") y verse bien al compartirse por WhatsApp (Open Graph con la foto del evento). |
| **Contenido** | Lo carga un administrador. También cualquier persona desde **"Publicá tu evento"**: esa propuesta queda **pendiente** hasta que un admin la modera. |
| **Idioma** | Español rioplatense, con voseo ("Publicá", "Sumate", "Recibí"). Las fechas se muestran siempre en hora de Argentina. |
| **A futuro** | Eventos destacados pagos, resumen semanal por WhatsApp e ingesta automática de eventos desde posts de Instagram de cuentas locales. |

### Secciones del sitio

| Ruta | Qué es |
| --- | --- |
| `/` | Home: hero con buscador, categorías, "Este finde", evento destacado, lugares, noticias |
| `/agenda` | Listado con filtros (`?cuando=hoy\|finde\|mes&categoria=&gratis=&q=`) |
| `/eventos/[slug]` | Ficha del evento: foto, fecha, lugar con mapa, precio, entradas, "Agregar al calendario", "Compartir por WhatsApp" |
| `/lugares`, `/lugares/[slug]` | Lugares de la ciudad y sus próximos eventos |
| `/noticias`, `/noticias/[slug]` | Noticias culturales |
| `/publicar` | Formulario público para proponer un evento |
| `/admin` | Panel de moderación (más adelante) |

---

## Arquitectura

```text
            Navegador (celular)
                   │
                   ▼
   ┌──────────────────────────────────┐
   │  frontend/  Next.js 16 (SSR/ISR) │  ← SEO, páginas, formularios
   └──────────────────────────────────┘
                   │ fetch desde el servidor (API_URL)
                   ▼
   ┌──────────────────────────────────┐
   │  backend/   Spring Boot 4 (REST) │  ← /api/v1, Swagger, JWT admin
   └──────────────────────────────────┘
                   │ JPA + Flyway
                   ▼
   ┌──────────────────────────────────┐
   │  PostgreSQL 17 (docker-compose)  │
   └──────────────────────────────────┘
```

- **El frontend llama a la API solo desde el servidor de Next**, nunca desde el navegador. Las páginas se renderizan en el servidor y se cachean unos 5 minutos (ISR), lo que es clave para el SEO y la velocidad en el celular.
- **Las imágenes** las sirve el backend en `/media/...` y las carga el navegador, así que su URL tiene que ser pública.
- **Deploy:** un VPS con **Dokploy**, con un Dockerfile multi-stage para cada aplicación.

### Stack

| Capa | Tecnología |
| --- | --- |
| Frontend | Next.js **16.5** (App Router, Cache Components), React 19, TypeScript estricto, Tailwind CSS **4**, `lucide-react`, tipografías Fraunces y Outfit (`next/font`) |
| Backend | Java **21**, Spring Boot **4.2**, Spring Web MVC, Spring Data JPA, Bean Validation, Spring Security + JWT, springdoc-openapi (Swagger), Lombok |
| Base de datos | PostgreSQL 17. Las migraciones se hacen **siempre** con Flyway (`ddl-auto=validate`) |
| Tests backend | JUnit 5 + Testcontainers (Postgres real en Docker) |
| Infra | Docker / docker-compose, Dokploy |

---

## Requisitos

| Herramienta | Versión | Para qué |
| --- | --- | --- |
| **Git** | cualquiera reciente | |
| **Node.js** | **22 LTS** (probado con 22.20) | Frontend |
| **npm** | 10+ (viene con Node) | Frontend |
| **Java JDK** | **21** | Backend. Maven **no** hace falta instalarlo: se usa el wrapper `mvnw` |
| **Docker Desktop** | reciente, **abierto** al trabajar | Postgres de desarrollo y tests con Testcontainers |

Editores recomendados: **VS Code** para el frontend e **IntelliJ IDEA** (Community alcanza) para el backend. El backend trae las configuraciones de ejecución en `backend/.run/`.

> El equipo desarrolla en **Windows**. Los comandos de abajo son para PowerShell. En macOS o Linux, usá `./mvnw` en lugar de `.\mvnw.cmd`.

---

## Puesta en marcha

### 1. Clonar

```powershell
git clone <url-del-repo> que-hay-ayacucho
cd que-hay-ayacucho
```

### 2. Backend (API en `http://localhost:8080`)

Con **Docker Desktop abierto**:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

- El perfil `dev` es el default. **Levanta solo el contenedor de Postgres** (17) usando el `docker-compose.yml` del repo del backend, que expone el puerto **5433** del host. Al frenar la app, Postgres sigue corriendo. También se puede levantar a mano con `docker compose up -d` desde la carpeta del backend.
- Credenciales: por defecto `quehay` / `quehay` / base `quehay`. Para cambiarlas, copiá `.env.example` a `.env` (no se commitea); docker compose lo lee solo.
- Flyway crea el esquema y, en `dev`, carga **datos de prueba**: unos 12 eventos entre hoy y las próximas 4 semanas, 4 lugares, 6 categorías y 3 noticias.
- **Swagger UI:** <http://localhost:8080/swagger-ui.html> · **OpenAPI JSON:** <http://localhost:8080/v3/api-docs>
- **Desde IntelliJ:** usá las configuraciones "Backend (dev, via Maven)" y "Tests".
- **Tests:** `.\mvnw.cmd test`. Necesitan Docker, porque usan Testcontainers.

### 3. Frontend (web en `http://localhost:3000`)

```powershell
cd frontend
npm install
copy .env.example .env.local
npm run dev
```

Abrí <http://localhost:3000>.

**No hace falta tener el backend levantado para trabajar en el frontend.** Con `USE_MOCKS=true` en `.env.local`, que es el valor por defecto del ejemplo, la capa de datos devuelve datos de prueba realistas de Ayacucho, con fotos. Para usar la API real, levantá el backend, poné `USE_MOCKS=false` y reiniciá `npm run dev`.

> Con el backend real, las páginas del front se cachean unos 5 minutos: un evento recién aprobado aparece enseguida en su ficha, pero la home y los listados que ya estaban en caché pueden tardar hasta 5 minutos en mostrarlo.

### Scripts del frontend

| Comando | Qué hace |
| --- | --- |
| `npm run dev` | Servidor de desarrollo (Turbopack) |
| `npm run build` | Build de producción. También chequea los tipos |
| `npm start` | Sirve el build de producción |
| `npm run lint` | ESLint |
| `npx tsc --noEmit` | Chequeo de tipos sin compilar |

### 4. Imagen Docker de producción (backend)

El backend tiene un `Dockerfile` multi-stage: compila con el Maven wrapper sobre un JDK 21 y la imagen final es un **JRE 21 Alpine**, con el jar separado en capas, **usuario no root** (`quehay`, uid 10001), perfil **`prod`** y **healthcheck** contra `/actuator/health/readiness`. El build **no corre los tests** (necesitan Docker por Testcontainers); los corre GitHub Actions, que además construye la imagen y la prueba contra un Postgres en cada PR.

**Construir** (desde la carpeta `backend/`):

```powershell
docker build -t quehay-backend .
```

**Correr** (ejemplo con un Postgres en la misma red de Docker):

```powershell
docker network create quehay
docker volume create quehay-media

docker run -d --name quehay-db --network quehay `
  -e POSTGRES_DB=quehay -e POSTGRES_USER=quehay -e POSTGRES_PASSWORD=cambiame `
  postgres:17-alpine

docker run -d --name quehay-backend --network quehay -p 8080:8080 `
  -e DB_URL=jdbc:postgresql://quehay-db:5432/quehay `
  -e DB_USERNAME=quehay -e DB_PASSWORD=cambiame `
  -e MEDIA_PUBLIC_URL=http://localhost:8080/media `
  -e CORS_ALLOWED_ORIGINS=http://localhost:3000 `
  -e JWT_SECRET=una-clave-al-azar-de-al-menos-32-caracteres `
  -e ADMIN_EMAIL=admin@example.com -e ADMIN_PASSWORD=una-clave-larga `
  -v quehay-media:/app/media `
  quehay-backend
```

Después: `docker ps` muestra el estado `healthy` cuando la app terminó de arrancar (Flyway incluido), y <http://localhost:8080/api/v1/categorias> responde. Los logs, con `docker logs -f quehay-backend`.

| Variable | ¿Obligatoria? | Default en la imagen | Descripción |
| --- | --- | --- | --- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | **Sí** | — | Conexión a Postgres (`jdbc:postgresql://host:5432/base`) |
| `MEDIA_PUBLIC_URL` | **Sí** | — | URL pública y absoluta de `/media`, sin barra final |
| `JWT_SECRET` | **Sí** | — | Clave de los tokens del admin, al menos 32 caracteres (`openssl rand -base64 48`) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Para usar el panel | — | Admin del panel (contraseña de al menos 12 caracteres). Se crea al arrancar; cambiar la contraseña y reiniciar la actualiza |
| `CORS_ALLOWED_ORIGINS` | Recomendada | `http://localhost:3000` | Origen del frontend en producción |
| `MEDIA_DIR` | No | `/app/media` | Carpeta de imágenes. **Montá ahí un volumen persistente** |
| `SPRING_PROFILES_ACTIVE` | No | `prod` | |
| `PORT` | No | `8080` | Puerto interno (el healthcheck lo usa) |
| `JAVA_OPTS` | No | `-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError` | Opciones de la JVM (la memoria se ajusta al límite del contenedor) |
| `PROPUESTAS_LIMITE_POR_IP`, `PROPUESTAS_VENTANA`, `SERVER_TOMCAT_REMOTEIP_INTERNAL_PROXIES` | No | ver [Variables de entorno](#variables-de-entorno) | |

Notas:

- **Volumen de imágenes:** sin un volumen en `/app/media`, las imágenes subidas se pierden en cada deploy. Un volumen con nombre (como `quehay-media`) hereda los permisos del usuario `quehay` la primera vez. Si usás una carpeta del host (bind mount), dale permisos de escritura al uid `10001` (`chown -R 10001:10001 /ruta/en/el/host`).
- **Dokploy:** aplicación de tipo *Dockerfile* apuntando a este repo, puerto `8080`, las variables de arriba y un *volume mount* en `/app/media`. El healthcheck de la imagen le indica cuándo el contenedor está listo.
- **Healthcheck:** `/actuator/health/readiness` (público, sin detalles en `prod`). También están `/actuator/health/liveness` y `/actuator/health`, que incluye la base de datos.
- Si falta una variable obligatoria, la app no arranca y el error aparece en `docker logs`.

---

## Variables de entorno

Nunca se commitean los archivos `.env` ni `.env.local`. Solo los `.env.example`.

### Frontend (`frontend/.env.local`)

| Variable | Ejemplo | Descripción |
| --- | --- | --- |
| `API_URL` | `http://localhost:8080/api/v1` | URL base de la API, **incluyendo `/api/v1`**. Solo la usa el servidor y se lee en runtime |
| `MEDIA_URL` | `http://localhost:8080/media` | Origen **público** de las imágenes del backend (acepta varios separados por comas). Se lee **en el build** para configurar `next/image` |
| `NEXT_PUBLIC_SITE_URL` | `http://localhost:3000` | URL pública del sitio, para los links canónicos, Open Graph y el sitemap |
| `USE_MOCKS` | `true` | `true` devuelve datos de prueba sin llamar al backend |
| `NEXT_PUBLIC_GOOGLE_MAPS_API_KEY` | | Por ahora no se usa. Será necesaria en el formulario "Publicá tu evento" (Google Places Autocomplete) |

### Backend (`.env` del repo del backend, a partir de `.env.example`)

| Variable | Descripción |
| --- | --- |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Credenciales de Postgres para docker-compose (default `quehay` en las tres) |
| `SPRING_PROFILES_ACTIVE` | `dev` (default) o `prod` |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Conexión a la base. En `dev` tienen defaults que apuntan a `localhost:5433` |
| `CORS_ALLOWED_ORIGINS` | Orígenes permitidos (en `dev`, `http://localhost:3000`) |
| `PORT` | Puerto del backend (default `8080`) |
| `MEDIA_DIR` | Carpeta donde se guardan las imágenes subidas (en Docker, un **volumen**). En `dev`: `./media-dev` |
| `MEDIA_PUBLIC_URL` | URL **pública y absoluta** de `/media` del backend, sin barra final (p. ej. `https://api.quehayayacucho.com.ar/media`). Con ella se arma `imagenUrl`. En `dev`: `http://localhost:8080/media` |
| `PROPUESTAS_LIMITE_POR_IP`, `PROPUESTAS_VENTANA` | Límite de propuestas públicas por IP (default `5` por `1h`) |
| `JWT_SECRET` | Clave para firmar los tokens del admin, **al menos 32 caracteres** (p. ej. `openssl rand -base64 48`). **Obligatoria en `prod`**; en `dev`, si falta, se genera una al azar en cada arranque |
| `JWT_DURACION` | Validez del token (default `8h`) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Admin del panel (contraseña de **al menos 12 caracteres**). Al arrancar se crea o se le actualiza la contraseña. Sin ellas no hay admin |
| `LOGIN_INTENTOS_POR_IP`, `LOGIN_VENTANA` | Intentos fallidos de login admitidos por IP (default `10` cada `15m`) |
| `SERVER_TOMCAT_REMOTEIP_INTERNAL_PROXIES` | Opcional. Regex de las IPs de los proxies de confianza (ver gotcha 7). Por defecto, localhost y redes privadas |

---

## Estructura del repositorio

```text
que-hay-ayacucho/
├── README.md                 ← este archivo
├── docs/
│   └── mockup-home.png           Mockup de referencia de la home
│
├── backend/                  Spring Boot: organizado por funcionalidad, no por capa
│   ├── CLAUDE.md                 Contexto técnico del backend
│   ├── docker-compose.yml        Postgres 17 de desarrollo (puerto 5433)
│   ├── .env.example              Variables del backend y de docker-compose
│   ├── src/main/java/com/quehay/
│   │   ├── evento/  lugar/  categoria/  noticia/  organizador/
│   │   ├── sitemap/  auth/  propuesta/  media/
│   │   ├── publicidad/           Comercios, anuncios, pagos, clics y precios
│   │   └── common/               Errores (ProblemDetail), paginación, CORS, slugs
│   └── src/main/resources/db/
│       ├── migration/            Migraciones Flyway V1, V2, … (todas las envs)
│       └── dev/                  Datos de prueba (solo perfil dev)
│
└── frontend/                 Next.js
    ├── CLAUDE.md                 Contexto técnico del frontend
    ├── app/                      Rutas (App Router), layout, estilos globales
    │   └── globals.css           Design tokens (colores, tipografías, sombras)
    ├── components/
    │   ├── layout/               Header, Footer, Logo, menú mobile
    │   └── ui/                   Componentes genéricos
    └── lib/
        ├── api/                  Capa de datos: tipos, cliente HTTP y mocks
        ├── fechas.ts             Fechas en hora de Ayacucho (rangos hoy/finde/mes, formateo)
        ├── formato.ts            Precio, "Cómo llegar", Instagram, normalización de texto
        └── site.ts               Nombre, URLs y navegación del sitio
```

> Los archivos `CLAUDE.md` tienen el contexto detallado de cada parte: stack, convenciones y decisiones. Vale la pena leerlos aunque no uses Claude Code.

---

## Contrato de la API

La **fuente de verdad** es la documentación OpenAPI del backend: **Swagger UI** en <http://localhost:8080/swagger-ui.html> y JSON en <http://localhost:8080/v3/api-docs>, con el backend levantado. En el frontend, los tipos TypeScript del contrato están en `frontend/lib/api/types.ts`. Resumen (base `/api/v1`):

| Método | Endpoint | Devuelve |
| --- | --- | --- |
| GET | `/eventos?desde=&hasta=&categoria=&gratis=&destacado=&q=&page=&size=` | Página de `EventoResumen` (solo los que no terminaron) |
| GET | `/eventos/{slug}` | `EventoDetalle` (un evento pasado también responde 200) |
| GET | `/lugares` · `/lugares/{slug}` | Lugares con `cantidadProximosEventos` · detalle con los próximos eventos |
| GET | `/categorias` | Música, Teatro, Ferias, Deportes, Gastronomía, Otros (más las que agregue el admin) |
| GET | `/noticias?page=&size=` · `/noticias/{slug}` | Noticias |
| GET | `/sitemap` | Slugs indexables con `actualizadoEn` |
| POST | `/eventos/propuestas` | Propuesta pública (multipart: `datos` JSON + `imagen` opcional). Queda `PENDIENTE` |
| POST | `/auth/login` | `{ token }` (JWT del admin, vence a las 8 h) |
| GET | `/anuncios?espacio=&categoria=` | Anuncios vigentes de comercios (`DESTACADO_ARRIBA`, `ENTRE_EVENTOS`, `VIDRIERA`), sin destino ni montos |
| POST | `/anuncios/{id}/clic` | `{ destinoUrl }` y suma un clic (el front redirige desde `/a/[id]`) |
| GET | `/publicidad/precios` | Precios de los espacios y del evento destacado, cupo de destacados por día |
| GET · POST · PUT · PATCH · DELETE | `/admin/eventos`, `/admin/lugares`, `/admin/noticias`, `/admin/categorias`, `POST /admin/media` | Panel de administración y moderación. Exigen `Authorization: Bearer <token>` |
| GET · POST · PUT · DELETE | `/admin/comercios` (+ `/{id}/pagos`, `/{id}/clics`), `/admin/cobros/proximos`, `/admin/publicidad/precios` | Publicidad: comercios, cobros ("Cobrado" extiende un mes), clics y precios |

Reglas importantes:

- **Fechas:** ISO-8601 con offset (`2026-12-12T21:00:00-03:00`). Siempre se muestran en `America/Argentina/Buenos_Aires`.
- **Paginación:** base **0**.
- **Filtro por días:** un evento de hasta 24 h cuenta solo por el día en que empieza. Uno de más de 24 h aparece en todos los días que abarca.
- **`horaAConfirmar: true`:** se muestra solo la fecha y "Hora a confirmar", nunca "00:00".
- **Campos que pueden venir en `null`:** muchos (imagen, lugar, precio, organizador…). La UI siempre tiene que contemplarlo.
- **Errores:** formato **ProblemDetail** (RFC 7807), con `detail` en español listo para mostrar y `errores: { campo: mensaje }` en las validaciones.

---

## Convenciones

### Generales

- El **dominio va en español** (`evento`, `lugar`, `fechaInicio`), sin tildes en los identificadores. El código de infraestructura puede ir en inglés.
- Los mensajes al usuario y los errores, en **español rioplatense**.
- **Slugs** autogenerados a partir del título (minúsculas, sin tildes, guiones y sufijo `-2`, `-3`, … si se repite).
- **El contrato de la API no se cambia sin acordarlo.** Si al frontend le falta un dato, se acuerda con quien trabaja en el backend en vez de inventar campos.

### Frontend

- **Mobile-first:** los estilos base son para el celular y se amplían con `sm:`, `md:` y `lg:`.
- **Server Components por defecto.** `"use client"` solo para lo interactivo: filtros, menú, formularios.
- **Las páginas y los componentes nunca hacen `fetch` directo.** Siempre importan de `@/lib/api`.
- Colores y tipografías solo desde los tokens de Tailwind (`bg-crema`, `text-bosque`, `bg-terracota`, `font-display`…), **nada de hex sueltos**.
- Todas las imágenes con `next/image`.
- Accesibilidad: `alt` descriptivo, foco visible y `aria-label` en los botones que solo tienen ícono.

### Backend

- Organizado **por funcionalidad** (`evento/`, `lugar/`…), no por capa.
- **DTOs como `record`**. Las entidades nunca se exponen en los controllers.
- **Todo cambio de esquema es una migración Flyway nueva** (`V5__...sql`). Nunca se edita una migración que ya existe.
- Lo sensible va siempre por variables de entorno.

### Diseño

- Paleta:
  - crema `#FBF7F0` (fondo)
  - verde bosque `#1F4D3A` (principal)
  - terracota `#E8622C` (acento)
- Tipografías:
  - **Fraunces** (serif "blanda") para títulos y logo
  - **Outfit** para texto e interfaz
- Referencia visual: [`docs/mockup-home.png`](docs/mockup-home.png), con imágenes más grandes y un estilo editorial de turismo.

---

## Cosas que conviene saber (gotchas)

1. **Next.js 16 no es el Next que quizás conocés.** Tiene **Cache Components** activado:
   - El ISR se hace con `"use cache"` y `cacheLife()`, **no** con `fetch(..., { next: { revalidate } })` ni con `export const revalidate`.
   - `new Date()` o `Math.random()` en un Server Component **rompen el prerender** si no están dentro de `"use cache"`.
   - `params` y `searchParams` son Promises.
   - La documentación correcta para esta versión viene incluida en `frontend/node_modules/next/dist/docs/`.
2. **No uses `TZDate` de `@date-fns/tz` en el frontend.** Su constructor llama a `new Date()` y rompe el prerender. Para fechas, usá los helpers de `lib/fechas.ts`, que funcionan con `Intl`.
3. **Los 404 de la API devuelven `null`, no lanzan un error.** Patrón: `const e = await getEvento(slug); if (!e) notFound();`. Un error lanzado dentro de `"use cache"` pierde su clase al serializarse.
4. **Postgres de dev escucha en el puerto 5433**, no en el 5432, para no chocar con un Postgres instalado localmente.
5. **`MEDIA_URL` se lee en el build**, no en runtime. Si cambia el dominio de las imágenes, hay que volver a compilar el frontend.
6. **Formulario "Publicá tu evento":** si el envío pasa por el servidor de Next, hay que reenviar la IP real del cliente en `X-Forwarded-For`, porque el backend limita las propuestas por IP. La parte `datos` del multipart tiene que ir con `Content-Type: application/json` (en Node: `form.append("datos", new Blob([JSON.stringify(datos)], { type: "application/json" }))`).
7. **IP real detrás de proxies:** el backend usa `server.forward-headers-strategy: native` (RemoteIpValve de Tomcat). Solo cree en `X-Forwarded-For` si la conexión viene de un **proxy de confianza** (localhost y redes privadas: la red de Docker donde viven Next y el proxy de Dokploy) y toma la primera IP de la derecha que no es de confianza, así que un cliente no puede falsear su IP. **Supuesto:** el backend no se expone a Internet sin pasar por ese proxy. Si la topología cambia, ajustar `SERVER_TOMCAT_REMOTEIP_INTERNAL_PROXIES`.
8. **Límite de propuestas en memoria:** es por instancia y se reinicia con la app. Alcanza para un solo contenedor; si se escala a varios, hay que moverlo a la base o a Redis.
9. **Imágenes en producción:** `MEDIA_DIR` tiene que ser un volumen persistente; si no, se pierden en cada deploy.
10. **Panel de admin en dev:** arrancá el backend con `ADMIN_EMAIL` y `ADMIN_PASSWORD` definidas (en PowerShell: `$env:ADMIN_EMAIL="admin@example.com"; $env:ADMIN_PASSWORD="una-clave-larga"`), hacé login en Swagger (`POST /auth/login`) y pegá el token en **Authorize**. Sin `JWT_SECRET`, los tokens dejan de valer cada vez que se reinicia la app.

---

## Estado y roadmap

### Frontend

- [x] 1. Proyecto, design tokens, tipografías, layout con header y footer
- [x] 2. Capa `lib/api` (tipos, cliente, mocks) y helpers de fechas
- [ ] 3. Home completa y responsive
- [ ] 4. Agenda con filtros y ficha de evento con SEO completo (metadata, OG, JSON-LD)
- [ ] 5. Lugares y noticias
- [ ] 6. Formulario "Publicá tu evento"
- [ ] 7. Sitemap, robots y Dockerfile

### Backend

- [x] 1. Proyecto, docker-compose, perfiles y Flyway
- [x] 2. Entidades, migraciones y datos de prueba
- [x] 3. Endpoints públicos de lectura, Swagger y tests (más los ajustes V4 pedidos por el front)
- [x] 4. Propuestas públicas y subida de imágenes
- [x] 5. Auth JWT, endpoints de admin (eventos, lugares, noticias, categorías, media) y moderación
- [ ] 6. Dockerfile de producción

- [x] Ingresos: publicidad de comercios (anuncios, cobros, clics, precios) y cupo de eventos destacados por día

**Después del MVP:** cobro online del destacado, resumen semanal por WhatsApp e ingesta desde Instagram.

---

## Cómo colaborar

1. Leé este README y el `CLAUDE.md` de la parte en la que vas a trabajar.
2. Trabajá en una rama propia (`feature/home-este-finde`, `fix/badge-fecha`…) y abrí un Pull Request contra `main`.
3. Antes de abrir el PR:
   - **frontend:** `npm run lint` y `npm run build`, sin errores
   - **backend:** `.\mvnw.cmd test`, en verde (GitHub Actions corre `mvnw verify` en cada PR)
4. Trabajamos **por etapas chicas**: una funcionalidad por PR, con una descripción breve de qué cambia y cómo probarlo.
5. Si tocás el contrato de la API, mantené al día la documentación de Swagger y `frontend/lib/api/types.ts`, y avisá a quien esté trabajando en la otra parte.

---

Hecho en Ayacucho ♥
