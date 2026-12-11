# Franchise API

API REST reactiva desarrollada en **Spring Boot 4.2.0** (Java 17) con **Spring WebFlux** y **R2DBC PostgreSQL** para gestionar franquicias, sucursales y productos con control de stock.

---

## Cumplimiento de la Prueba Técnica

| Requisito | Estado | Detalle en el repositorio |
| :--- | :--- | :--- |
| Proyecto en Spring Boot | Implementado | Spring Boot `4.2.0` + Java `17` (`pom.xml`) |
| Programación funcional y reactiva | Implementado | `Mono` / `Flux` con WebFlux y R2DBC (`spring-boot-starter-webflux`, `spring-boot-starter-data-r2dbc`) |
| Persistencia de datos | Implementado | PostgreSQL con esquema en `src/main/resources/schema.sql` |
| Agregar nueva franquicia | Implementado | `POST /api/v1/franchises` |
| Agregar nueva sucursal a franquicia | Implementado | `POST /api/v1/franchises/{franchiseId}/branches` |
| Agregar nuevo producto a sucursal | Implementado | `POST /api/v1/branches/{branchId}/products` |
| Eliminar producto de sucursal | Implementado | `DELETE /api/v1/branches/{branchId}/products/{productId}` |
| Modificar stock de producto | Implementado | `PATCH /api/v1/products/{productId}/stock` |
| Producto con más stock por sucursal de una franquicia | Implementado | `GET /api/v1/franchises/{franchiseId}/top-stock-products` |
| Actualizar nombre de franquicia (Plus) | Implementado | `PATCH /api/v1/franchises/{franchiseId}/name` |
| Actualizar nombre de sucursal (Plus) | Implementado | `PATCH /api/v1/branches/{branchId}/name` |
| Actualizar nombre de producto (Plus) | Implementado | `PATCH /api/v1/products/{productId}/name` |
| Empaquetado con Docker (Plus) | Implementado | `Dockerfile` multi-stage (Java 17) y `docker-compose.yml` con PostgreSQL 16 |
| Infraestructura como código con Terraform (Plus) | Implementado | `terraform/` (`render-oss/render`: PostgreSQL 16 + Web Service Docker, `cloudflare/cloudflare`: DNS `CNAME`) |
| Despliegue en la nube (Plus) | Desplegado | En vivo en [api.upegui.xyz](https://api.upegui.xyz/swagger-ui.html) (Render + Cloudflare DNS) |

---

## Prerrequisitos

- **Java 17**
- **Maven Wrapper** incluido (`./mvnw` en Unix/macOS, `mvnw.cmd` en Windows)
- **PostgreSQL** accesible desde el entorno local

---

## Variables de entorno

Definidas en `src/main/resources/application.properties` y procesadas al arranque por `PostgresUrlEnvironmentPostProcessor`:

| Variable | Descripción | Requerida | Valor por defecto |
| :--- | :--- | :--- | :--- |
| `DB_URL` | URL de conexión PostgreSQL (`postgresql://...`, `postgres://...` o `r2dbc:...`). Se mapea automáticamente a `spring.r2dbc.url`, `username` y `password` si `spring.r2dbc.url` no está definida. | Sí (si no se define `spring.r2dbc.url`) | — |
| `PORT` | Puerto HTTP del servidor embebido. | No | `8080` |
| `SQL_INIT_MODE` | Modo de ejecución de `schema.sql` al iniciar (`always`, `embedded`, `never`). | No | `always` |
| `LOG_FORMAT` | Formato de salida de logs estructurados en consola. | No | `logstash` |

---

## Instalación y ejecución local (Quickstart)

1. Asegúrate de tener una base de datos PostgreSQL en ejecución y exporta `DB_URL`:

```bash
export DB_URL="postgresql://<usuario>:<password>@localhost:5432/<base_de_datos>"
```

2. Inicia la aplicación con el Maven Wrapper:

```bash
./mvnw spring-boot:run
```

3. Verifica que el servicio esté arriba mediante Spring Boot Actuator (`http://localhost:8080` por defecto):

- `GET /actuator/health`
- `GET /actuator/info`

---

## Estructura del proyecto

```text
accenture-api/
├── .github/
│   └── workflows/
│       └── ci.yml                         # CI: pruebas con PostgreSQL, Docker build y Terraform
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   ├── com/accenture/franchise/
│   │   │   │   ├── config/                # Logger estructurado y parser de DB_URL
│   │   │   │   │   ├── AppLogger.java
│   │   │   │   │   └── PostgresUrlEnvironmentPostProcessor.java
│   │   │   │   ├── controladores/         # Endpoints REST reactivos (/api/v1)
│   │   │   │   │   ├── BranchController.java
│   │   │   │   │   ├── FranchiseController.java
│   │   │   │   │   └── ProductController.java
│   │   │   │   ├── dtos/                  # Records de entrada, salida y paginación
│   │   │   │   │   ├── BranchDetailResponse.java
│   │   │   │   │   ├── BranchRequest.java
│   │   │   │   │   ├── BranchResponse.java
│   │   │   │   │   ├── BranchTopProductResponse.java
│   │   │   │   │   ├── FranchiseDetailResponse.java
│   │   │   │   │   ├── FranchiseRequest.java
│   │   │   │   │   ├── FranchiseResponse.java
│   │   │   │   │   ├── PageResponse.java
│   │   │   │   │   ├── ProductRequest.java
│   │   │   │   │   ├── ProductResponse.java
│   │   │   │   │   ├── UpdateNameRequest.java
│   │   │   │   │   └── UpdateStockRequest.java
│   │   │   │   ├── errores/               # Manejo global de excepciones HTTP
│   │   │   │   │   ├── ApiErrorResponse.java
│   │   │   │   │   ├── DuplicateResourceException.java
│   │   │   │   │   ├── GlobalExceptionHandler.java
│   │   │   │   │   └── ResourceNotFoundException.java
│   │   │   │   ├── libreria/              # Pipeline parametrizado de filtros SQL
│   │   │   │   │   └── QueryFilterPipeline.java
│   │   │   │   ├── modelos/               # Entidades de dominio
│   │   │   │   │   ├── Branch.java
│   │   │   │   │   ├── Franchise.java
│   │   │   │   │   └── Product.java
│   │   │   │   ├── repositorios/          # Puertos de persistencia e impl. R2DBC
│   │   │   │   │   ├── r2dbc/
│   │   │   │   │   │   ├── PostgresBranchRepository.java
│   │   │   │   │   │   ├── PostgresFranchiseRepository.java
│   │   │   │   │   │   └── PostgresProductRepository.java
│   │   │   │   │   ├── BranchRepository.java
│   │   │   │   │   ├── FranchiseRepository.java
│   │   │   │   │   └── ProductRepository.java
│   │   │   │   ├── servicios/             # Lógica de negocio reactiva
│   │   │   │   │   ├── BranchService.java
│   │   │   │   │   ├── FranchiseService.java
│   │   │   │   │   └── ProductService.java
│   │   │   │   └── FranchiseApiApplication.java
│   │   │   └── HelloWorld.java
│   │   └── resources/
│   │       ├── META-INF/
│   │       │   └── spring.factories
│   │       ├── application.properties     # Configuración de puerto, R2DBC y logs
│   │       └── schema.sql                 # DDL de franchises, branches y products
│   └── test/                              # Pruebas unitarias, repositorios y E2E
│       └── java/com/accenture/franchise/
│           ├── config/
│           │   ├── JestStyleExtension.java
│           │   └── PostgresUrlEnvironmentPostProcessorTests.java
│           ├── controladores/
│           │   ├── BranchController.http
│           │   └── FranchiseController.http
│           ├── e2e/
│           │   ├── BranchControllerE2ETests.java
│           │   ├── E2ETestTemplate.java
│           │   ├── FranchiseControllerE2ETests.java
│           │   └── ProductControllerE2ETests.java
│           ├── errores/
│           │   └── GlobalExceptionHandlerTests.java
│           ├── libreria/
│           │   └── QueryFilterPipelineTests.java
│           ├── repositorios/
│           │   ├── PostgresFranchiseRepositoryTests.java
│           │   ├── PostgresProductRepositoryTests.java
│           │   └── RepositoryTestTemplate.java
│           ├── unitarias/
│           │   ├── BranchServiceTests.java
│           │   ├── FranchiseServiceTests.java
│           │   ├── ProductServiceTests.java
│           │   └── ServiceTestBase.java
│           └── FranchiseApiApplicationTests.java
├── .dockerignore
├── Dockerfile                             # Build multi-stage Temurin 17
├── docker-compose.yml                     # PostgreSQL 16 + API
├── mvnw
├── mvnw.cmd
├── pom.xml
└── terraform/                             # IaC $0 en Render + Cloudflare DNS
    ├── main.tf
    ├── outputs.tf
    ├── terraform.tfvars.example
    ├── tf.sh
    ├── variables.tf
    └── versions.tf
```

---

## Ejecución con Docker

1. Construye y levanta PostgreSQL 16 + la API:

```bash
docker compose up --build -d
```

2. Verifica salud y Swagger:

- `GET http://localhost:8080/actuator/health`
- `http://localhost:8080/swagger-ui.html`

---

## Infraestructura como Código (Terraform: Render + Cloudflare)

La carpeta `terraform/` aprovisiona en tier gratuito (`$0`):
- Base de datos `render_postgres` (PostgreSQL 16).
- Servicio web `render_web_service` ejecutando el `Dockerfile` (con `custom_domain` opcional).
- Registro `CNAME` opcional en Cloudflare (`cloudflare_dns_record`, `proxied = false`) apuntando al servicio de Render.

1. Copia `terraform/terraform.tfvars.example` a `terraform/terraform.tfvars` y completa tu `repo_url` (y opcionalmente `custom_domain` / `cloudflare_zone_id`).
2. Exporta tus credenciales (o cárgalas desde `.env` con `./terraform/tf.sh`) y aplica:

```bash
export RENDER_API_KEY="<tu-render-api-key>"
export RENDER_OWNER_ID="<tu-render-owner-id>"
# Opcional si gestionas el CNAME en Cloudflare:
export CLOUDFLARE_API_TOKEN="<tu-cloudflare-api-token>"
export CLOUDFLARE_ZONE_ID="<tu-cloudflare-zone-id>"

./terraform/tf.sh init
./terraform/tf.sh plan
./terraform/tf.sh apply
```

---

## CI/CD (GitHub Actions)

El flujo `.github/workflows/ci.yml` se ejecuta en `push` y `pull_request` a `main`:
- Levanta `postgres:16-alpine` y ejecuta `./mvnw -B test`.
- Verifica la construcción de la imagen Docker (`docker build`).
- Valida formato y sintaxis de Terraform (`terraform fmt -check`, `terraform validate`).
- En `push` a `main` (tras pasar los checks anteriores), dispara el despliegue en Render vía `RENDER_DEPLOY_HOOK_URL`.

---

## Modelo de datos

El esquema inicial (`src/main/resources/schema.sql`) define tres tablas relacionales con borrado en cascada (`ON DELETE CASCADE`):

- **`franchises`**: `id`, `name` (único), `created_at`, `updated_at`
- **`branches`**: `id`, `franchise_id` (FK a `franchises`), `name` (único por franquicia), `created_at`, `updated_at`
- **`products`**: `id`, `branch_id` (FK a `branches`), `name` (único por sucursal), `stock` (`CHECK (stock >= 0)`), `created_at`, `updated_at`
- **Índices**: `idx_branches_franchise_id` y `idx_products_branch_stock_desc` (optimiza la consulta del producto con mayor stock por sucursal).

---

## Documentación de la API (Swagger / OpenAPI)

La especificación y documentación interactiva de los endpoints bajo `/api/v1` se generan automáticamente con `springdoc-openapi-starter-webflux-ui`:

- **Producción (Render + Cloudflare):**
  - **Swagger UI:** `https://api.upegui.xyz/swagger-ui.html`
  - **OpenAPI JSON:** `https://api.upegui.xyz/v3/api-docs`
  - **Health:** `https://api.upegui.xyz/actuator/health`

> [!WARNING]
> Desplegado en el plan gratuito de Render, monitoreado con UptimeRobot cada 5 minutos para evitar el apagado por inactividad. Una primera petición puede tardar si el servicio se reinicia.

- **Local (`http://localhost:8080` por defecto):**
  - **Swagger UI:** `GET /swagger-ui.html`
  - **OpenAPI JSON:** `GET /v3/api-docs`

### Reglas de negocio destacadas

- **`GET /api/v1/franchises/{franchiseId}/top-stock-products`**:
  - Retorna **un producto por sucursal**; en caso de empate en el stock máximo dentro de una misma sucursal, desempata de forma determinista por el **`productId` menor**.
  - Las sucursales sin productos se **omiten** del resultado (no se devuelven con producto `null`).
- **Validación de nombres**: Todos los DTOs de entrada rechazan cadenas vacías o compuestas solo por espacios (`@NotBlank` y `@Size(min = 1, max = 150)`).
- **Eliminación segura (`DELETE /api/v1/branches/{branchId}/products/{productId}`)**: Verifica pertenencia a la sucursal (`WHERE id = :id AND branch_id = :branchId`); si el producto pertenece a otra sucursal responde `404 Not Found` sin eliminarlo.

---

## Pruebas

El proyecto incluye pruebas unitarias de servicios, pruebas de repositorios R2DBC, pruebas de `QueryFilterPipeline`, `GlobalExceptionHandler` y pruebas E2E de controladores.

Para ejecutar la suite completa:

```bash
./mvnw test
```
