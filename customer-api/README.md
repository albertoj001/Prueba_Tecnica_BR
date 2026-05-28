# Customer Management API

API RESTful para gestión de clientes, desarrollada con **Java 21** y **Quarkus 3.9.4**.

---

## Índice

1. [Descripción de la solución](#descripción-de-la-solución)
2. [Arquitectura](#arquitectura)
3. [Requisitos cumplidos](#requisitos-cumplidos)
4. [Estructura del proyecto](#estructura-del-proyecto)
5. [Modelo de datos](#modelo-de-datos)
6. [Endpoints de la API](#endpoints-de-la-api)
7. [Configuración y ejecución](#configuración-y-ejecución)
8. [Variables de entorno (producción)](#variables-de-entorno-producción)
9. [Pruebas unitarias](#pruebas-unitarias)
10. [Decisiones de diseño](#decisiones-de-diseño)
11. [Diagrama de flujo](#diagrama-de-flujo)

---

## Descripción de la solución

El servicio expone una API REST que permite realizar operaciones CRUD completas sobre una entidad `Customer`. Integra el servicio externo [restcountries.com](https://restcountries.com) para obtener el gentilicio del país del cliente al momento de creación o actualización, almacenándolo en base de datos para evitar llamadas repetitivas (estrategia de caché simple).

---

## Arquitectura

El proyecto sigue una **arquitectura en capas** clásica con separación clara de responsabilidades:

```
┌────────────────────────────────────────────┐
│            HTTP Client / Swagger UI         │
└─────────────────────┬──────────────────────┘
                      │ HTTP JSON
┌─────────────────────▼──────────────────────┐
│         Resource Layer (JAX-RS)             │
│   CustomerResource  @Path /api/v1/customers │
│   - Deserializa JSON                        │
│   - Valida con Bean Validation              │
│   - Devuelve códigos HTTP correctos         │
└─────────────────────┬──────────────────────┘
                      │ DTOs
┌─────────────────────▼──────────────────────┐
│         Service Layer (CDI @ApplicationScoped)│
│   CustomerService                           │
│   - Lógica de negocio                       │
│   - Orquesta repositorio + cliente externo  │
│   - @Transactional en escrituras            │
└──────────────┬──────────────┬──────────────┘
               │              │
┌──────────────▼───┐  ┌───────▼──────────────┐
│  Repository Layer│  │  External Client       │
│ CustomerRepository│  │ RestCountriesClient   │
│ (Panache JPA)    │  │ (MicroProfile REST)    │
└──────────────┬───┘  └───────┬──────────────┘
               │              │ HTTPS
┌──────────────▼───┐  ┌───────▼──────────────┐
│  H2 / PostgreSQL │  │  restcountries.com    │
└──────────────────┘  └───────────────────────┘
```

### Componentes principales

| Componente | Tecnología | Responsabilidad |
|---|---|---|
| `CustomerResource` | JAX-RS / RESTEasy Reactive | Capa HTTP, serialización JSON, validación de entrada |
| `CustomerService` | CDI `@ApplicationScoped` | Lógica de negocio, orquestación |
| `CustomerRepository` | Panache JPA | Acceso a datos, queries personalizadas |
| `CustomerMapper` | MapStruct | Conversión DTO ↔ Entity |
| `RestCountriesClient` | MicroProfile REST Client | Cliente HTTP para restcountries.com |
| `GlobalExceptionMapper` | JAX-RS `@Provider` | Manejo centralizado de errores |

---

## Requisitos cumplidos

### Funcionales

| # | Requisito | Endpoint |
|---|---|---|
| 1 | Crear cliente | `POST /api/v1/customers` |
| 2 | Obtener todos los clientes | `GET /api/v1/customers` |
| 3 | Filtrar clientes por país | `GET /api/v1/customers?country=DO` |
| 4 | Obtener cliente por ID | `GET /api/v1/customers/{id}` |
| 5 | Actualizar email, dirección, teléfono y país | `PATCH /api/v1/customers/{id}` |
| 6 | Eliminar cliente | `DELETE /api/v1/customers/{id}` |

### No Funcionales

| # | Requisito | Implementación |
|---|---|---|
| 1 | Java + Quarkus | Java 21, Quarkus 3.9.4 |
| 2 | Base de datos | H2 (dev/test), PostgreSQL (producción) |
| 3 | Pruebas unitarias | JUnit 5 + Mockito + RestAssured |
| 4 | Diagrama de arquitectura | Ver sección [Arquitectura](#arquitectura) |
| 5 | JSON para intercambio | Jackson / RESTEasy Reactive Jackson |
| 6 | Buenas prácticas | Capas, DTOs, excepciones de dominio, MapStruct |
| 7 | Documentación | Este README + Swagger UI en `/swagger-ui` |
| 8 | Integridad de datos | Constraints BD + Bean Validation + transacciones |

---

## Estructura del proyecto

```
customer-api/
├── pom.xml
├── README.md
└── src/
    ├── main/
    │   ├── java/com/empresa/customer/
    │   │   ├── client/
    │   │   │   └── RestCountriesClient.java     # Cliente HTTP externo (restcountries.com)
    │   │   ├── dto/
    │   │   │   └── CustomerDto.java             # CreateRequest, UpdateRequest, Response
    │   │   ├── entity/
    │   │   │   └── Customer.java                # Entidad JPA con Panache
    │   │   ├── exception/
    │   │   │   ├── CustomerException.java       # Excepciones de dominio
    │   │   │   └── GlobalExceptionMapper.java   # Mapeo de excepciones a HTTP
    │   │   ├── mapper/
    │   │   │   └── CustomerMapper.java          # MapStruct DTO ↔ Entity
    │   │   ├── repository/
    │   │   │   └── CustomerRepository.java      # Panache Repository
    │   │   ├── resource/
    │   │   │   └── CustomerResource.java        # Controlador JAX-RS
    │   │   └── service/
    │   │       └── CustomerService.java         # Lógica de negocio
    │   └── resources/
    │       └── application.properties           # Configuración Quarkus
    └── test/
        ├── java/com/empresa/customer/
        │   ├── resource/
        │   │   └── CustomerResourceTest.java    # Tests HTTP con RestAssured
        │   └── service/
        │       └── CustomerServiceTest.java     # Tests unitarios con Mockito
        └── resources/
            └── application.properties          # Config de pruebas (H2)
```

---

## Modelo de datos

### Tabla `customers`

| Columna | Tipo | Restricciones | Descripción |
|---|---|---|---|
| `id` | VARCHAR(36) | PK, NOT NULL | UUID generado automáticamente |
| `first_name` | VARCHAR(100) | NOT NULL | Primer nombre (requerido) |
| `middle_name` | VARCHAR(100) | NULL | Segundo nombre (opcional) |
| `last_name` | VARCHAR(100) | NOT NULL | Primer apellido (requerido) |
| `second_last_name` | VARCHAR(100) | NULL | Segundo apellido (opcional) |
| `email` | VARCHAR(255) | NOT NULL, UNIQUE | Correo (único en el sistema) |
| `address` | VARCHAR(500) | NOT NULL | Dirección postal |
| `phone` | VARCHAR(20) | NOT NULL | Teléfono (formato E.164) |
| `country_code` | VARCHAR(3) | NOT NULL | Código ISO 3166-1 alfa-2/3 |
| `demonym` | VARCHAR(100) | NULL | Gentilicio del país |
| `created_at` | TIMESTAMP | NOT NULL | Timestamp de creación |
| `updated_at` | TIMESTAMP | NOT NULL | Timestamp de última actualización |

**Índices:**
- `idx_customer_email` (UNIQUE) — consultas por email
- `idx_customer_country` — consultas por país

---

## Endpoints de la API

La documentación interactiva completa está disponible en Swagger UI:
```
http://localhost:8080/swagger-ui
```

### POST `/api/v1/customers` — Crear cliente

**Request:**
```json
{
  "firstName": "Juan",
  "middleName": "Carlos",
  "lastName": "Pérez",
  "secondLastName": "García",
  "email": "juan.perez@example.com",
  "address": "Calle Primera #10, Santo Domingo",
  "phone": "+18091234567",
  "countryCode": "DO"
}
```

**Response 201 Created:**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "firstName": "Juan",
  "middleName": "Carlos",
  "lastName": "Pérez",
  "secondLastName": "García",
  "email": "juan.perez@example.com",
  "address": "Calle Primera #10, Santo Domingo",
  "phone": "+18091234567",
  "countryCode": "DO",
  "demonym": "Dominican",
  "createdAt": "2024-01-15T10:30:00",
  "updatedAt": "2024-01-15T10:30:00"
}
```

**Códigos de error:**
| Código | Causa |
|---|---|
| 400 | Campos requeridos ausentes, formato email/teléfono inválido |
| 409 | El email ya existe en el sistema |
| 422 | Código de país inválido o no encontrado en restcountries.com |

---

### GET `/api/v1/customers` — Listar todos

```
GET /api/v1/customers
```
Retorna array JSON con todos los clientes. Array vacío `[]` si no hay ninguno.

---

### GET `/api/v1/customers?country={code}` — Filtrar por país

```
GET /api/v1/customers?country=DO
```
Filtra por código ISO 3166-1. La búsqueda es case-insensitive.

---

### GET `/api/v1/customers/{id}` — Obtener por ID

```
GET /api/v1/customers/550e8400-e29b-41d4-a716-446655440000
```

**Respuestas:** 200 OK / 404 Not Found

---

### PATCH `/api/v1/customers/{id}` — Actualizar parcialmente

Solo se permite modificar: `email`, `address`, `phone`, `countryCode`. Los campos no enviados no se modifican.

```json
{
  "email": "nuevo@example.com",
  "phone": "+18097654321"
}
```

**Respuestas:** 200 OK / 400 / 404 / 409 / 422

---

### DELETE `/api/v1/customers/{id}` — Eliminar

```
DELETE /api/v1/customers/550e8400-e29b-41d4-a716-446655440000
```

**Respuestas:** 204 No Content / 404 Not Found

---

## Configuración y ejecución

### Prerrequisitos

- Java 21+
- Maven 3.8+
- (Producción) PostgreSQL 14+

### Modo desarrollo (H2 en memoria)

```bash
cd customer-api
mvn quarkus:dev
```

La aplicación inicia en `http://localhost:8080`.
Swagger UI disponible en `http://localhost:8080/swagger-ui`.

### Compilar y ejecutar JAR

```bash
mvn clean package -DskipTests
java -jar target/quarkus-app/quarkus-run.jar
```

### Ejecutar pruebas

```bash
mvn test
```

---

## Variables de entorno (producción)

| Variable | Default | Descripción |
|---|---|---|
| `DB_HOST` | `localhost` | Host del servidor PostgreSQL |
| `DB_PORT` | `5432` | Puerto de PostgreSQL |
| `DB_NAME` | `customerdb` | Nombre de la base de datos |
| `DB_USER` | `postgres` | Usuario de la base de datos |
| `DB_PASSWORD` | `secret` | Contraseña de la base de datos |

Ejemplo de ejecución en producción:

```bash
DB_HOST=my-db-server \
DB_NAME=customers_prod \
DB_USER=api_user \
DB_PASSWORD=s3cur3P@ss \
java -Dquarkus.profile=prod -jar target/quarkus-app/quarkus-run.jar
```

---

## Pruebas unitarias

El proyecto incluye dos conjuntos de pruebas:

### `CustomerServiceTest`
Pruebas unitarias puras de la lógica de negocio. Usa `@InjectMock` para aislar el servicio del repositorio y del cliente externo.

**Casos cubiertos:**
- ✅ Crear cliente exitosamente
- ✅ Lanzar excepción si el email ya existe
- ✅ Lanzar excepción si el código de país es inválido
- ✅ Listar todos los clientes
- ✅ Listar clientes por país
- ✅ Obtener cliente por ID
- ✅ Lanzar excepción si el ID no existe (findById)
- ✅ Actualizar campos permitidos
- ✅ Lanzar excepción si no se envían campos en PATCH
- ✅ Lanzar excepción si el nuevo email ya pertenece a otro cliente
- ✅ Actualizar el gentilicio cuando se cambia el país
- ✅ Eliminar cliente existente
- ✅ Lanzar excepción si el ID no existe (delete)

### `CustomerResourceTest`
Pruebas de integración HTTP con RestAssured. Mockea el servicio para verificar la capa HTTP.

**Casos cubiertos:**
- ✅ POST: 201 Created con Location header
- ✅ POST: 400 por campos faltantes
- ✅ POST: 400 por email inválido
- ✅ POST: 409 por email duplicado
- ✅ GET: 200 con lista de clientes
- ✅ GET: 200 con lista vacía
- ✅ GET: 200 filtrado por país
- ✅ GET /{id}: 200 cuando existe
- ✅ GET /{id}: 404 cuando no existe
- ✅ PATCH: 200 al actualizar
- ✅ PATCH: 400 con body vacío
- ✅ DELETE: 204 al eliminar
- ✅ DELETE: 404 cuando no existe

---

## Decisiones de diseño

### UUID como clave primaria
Se eligió UUID (generado en `@PrePersist`) en lugar de secuencias numéricas porque:
- No expone información sobre el volumen de datos del sistema.
- Funciona en entornos distribuidos sin riesgo de colisión.
- El ID puede generarse en el cliente antes de persistir (útil para idempotencia).

### PATCH en lugar de PUT para actualización
El enunciado restringe los campos actualizables (solo email, dirección, teléfono y país). PATCH comunica semánticamente una actualización parcial, mientras que PUT implica reemplazo completo. Se usó la estrategia `NullValuePropertyMappingStrategy.IGNORE` en MapStruct para omitir automáticamente los campos nulos.

### Caché del gentilicio en base de datos
En lugar de consultar restcountries.com en cada lectura de un cliente, el gentilicio se consulta solo al crear o al cambiar el país, y se almacena en la BD. Esto evita latencia en lecturas y protege el sistema ante fallas del servicio externo.

### Separación DTO / Entity
Los objetos de request/response están separados de la entidad JPA para:
- Controlar exactamente qué datos se exponen en la API.
- Evitar que cambios en el modelo de BD rompan el contrato de la API.
- Permite evolucionar la API y el schema de BD independientemente.

### Excepciones de dominio tipadas
Cada caso de error tiene su propia excepción (no `RuntimeException` genérica), mapeadas a códigos HTTP en `GlobalExceptionMapper`. Esto hace el código del servicio expresivo y testeable.

---

## Diagrama de flujo

### Flujo de creación de cliente (POST)

```mermaid
sequenceDiagram
    participant C as Cliente HTTP
    participant R as CustomerResource
    participant S as CustomerService
    participant Repo as CustomerRepository
    participant Ext as restcountries.com
    participant DB as Base de Datos

    C->>R: POST /api/v1/customers (JSON)
    R->>R: Bean Validation (@Valid)
    R->>S: create(CreateRequest)
    S->>Repo: findByEmail(email)
    Repo->>DB: SELECT WHERE email=?
    DB-->>Repo: empty
    Repo-->>S: Optional.empty()
    S->>Ext: GET /v3.1/alpha/DO?fields=demonyms
    Ext-->>S: [{demonyms: {eng: {m: "Dominican"}}}]
    S->>S: mapper.toEntity(request)
    S->>Repo: persist(customer)
    Repo->>DB: INSERT INTO customers
    DB-->>Repo: OK
    Repo-->>S: customer (con UUID asignado)
    S->>S: mapper.toResponse(customer)
    S-->>R: CustomerDto.Response
    R-->>C: 201 Created + Location header
```

### Manejo de errores

```
Error de Dominio                    HTTP Response
─────────────────────────────────────────────────
CustomerNotFoundException      →    404 Not Found
DuplicateEmailException        →    409 Conflict
InvalidCountryCodeException    →    422 Unprocessable Entity
EmptyUpdateException           →    400 Bad Request
ConstraintViolationException   →    400 Bad Request + violations map
```
