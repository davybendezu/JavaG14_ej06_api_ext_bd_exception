# SUNAT - Consulta y Registro de RUC

Microservicio desarrollado con **Java 17** y **Spring Boot 4.0.2** que consume la API externa de Decolecta para consultar información de contribuyentes por RUC, persiste los resultados en PostgreSQL y expone endpoints REST.

---

## Tecnologías

Tecnología             | Versión  |
|----------------------|----------|
Java                   | 17       |
Spring Boot            | 4.0.2    |
Spring Cloud OpenFeign | 2025.1.1 |
Spring Data JPA        | -        |
PostgreSQL             | 15.16    |
Maven                  | -        |

---

## Requisitos previos

- Java 17 instalado
- Maven instalado
- PostgreSQL corriendo en `localhost:5434`
- Base de datos `bdjava_sunat` creada
- Token de API de Decolecta válido

---

## Configuración

### 1. Base de datos

Crear la base de datos en PostgreSQL:

```sql
CREATE DATABASE bdjava_sunat;
```

### 2. Token de Decolecta (`DECOLECTA_TOKEN`)

El token se configura directamente en el archivo `application.properties`:

```properties
decoleta.token=sk_XXXX.XXXXXXXXXXXXXXXXXXXXXXXXXX
```

Para obtener un token válido, ingresar a [https://app.decolecta.com] y generarlo desde el panel de configuración de API.

> **Importante:** No compartir el token en repositorios públicos. El `application-local.properties` están incluidos en `.gitignore` para proteger credenciales.

### 3. `application.properties`

```properties
spring.application.name=sunat

spring.datasource.url=jdbc:postgresql://localhost:5434/bdjava_sunat
spring.datasource.username=${NOMBRE_USUARIO_BASE_DATOS}
spring.datasource.password=${CONTRASEÑA_USUARIO_BASE_DATOS}

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

decoleta.token=${TOKEN_GENERADO_PARA_USUARIO}
decoleta.base-url=https://api.decolecta.com
```

---

## Cómo correr el proyecto

### Opción A — Maven Wrapper

```bash
./mvnw spring-boot:run
```

### Opción B — Maven instalado

```bash
mvn spring-boot:run
```

### Opción C — JAR compilado

```bash
mvn clean package -DskipTests
java -jar target/sunat-0.0.1-SNAPSHOT.jar
```

El servicio levanta en: `http://localhost:8080`

Las tablas se crean automáticamente con `ddl-auto=update` al iniciar.

---

## Endpoints disponibles

| Método | URL                              | Descripción                                |
|--------|----------------------------------|--------------------------------------------|
| GET    | `/api/sunat/ruc/{ruc}`           | Consulta un RUC y persiste el resultado    |
| GET    | `/api/sunat/ruc/{ruc}/consultas` | Retorna el historial de consultas exitosas |

---

## Scripts de ejemplo — Postman

> Se adjunta la colección Postman en `evidencia/decoleta.postman_collection.json`. Importarla desde Postman: **File → Import → seleccionar el archivo**.

### 1. Consulta RUC válido

```
GET http://localhost:8080/api/sunat/ruc/20117592899
```

**Respuesta esperada (200 OK):**
```json
{
  "id": 1,
  "ruc": "20117592899",
  "razonSocial": "NOMBRE DE LA EMPRESA S.A.",
  "estado": "ACTIVO",
  "condicion": "HABIDO",
  "direccion": "AV. EJEMPLO 123",
  "ubigeo": "150101",
  "departamento": "LIMA",
  "provincia": "LIMA",
  "distrito": "LIMA",
  "esAgenteRetencion": false,
  "esBuenContribuyente": false,
  "createdAt": "2026-02-23T10:00:00",
  "consultas": [...]
}
```

**Efecto en BD:** Se crea o actualiza un registro en `company` y se guarda un registro en `consulta` con `resultado=SUCCESS` y `provider_status_code=200`.

---

### 2. Historial de consultas

```
GET http://localhost:8080/api/sunat/ruc/20117592899/consultas
```

**Respuesta esperada (200 OK):**
```json
[
  {
    "id": 1,
    "rucConsultado": "20117592899",
    "resultado": "SUCCESS",
    "mensajeError": null,
    "providerStatusCode": 200,
    "createdAt": "2026-02-23T10:00:00"
  }
]
```

---

### 3. RUC inválido — formato mayor a 11 dígitos

```
GET http://localhost:8080/api/sunat/ruc/1234567890123
```

**Respuesta esperada (400 Bad Request):**
```json
{
  "message": "RUC debe tener exactamente 11 dígitos"
}
```

**Efecto en BD:** Se guarda en `consulta_auditoria` con `resultado=ERROR` y `provider_status_code=400`.

---

### 4. RUC inválido — formato menor a 11 dígitos

```
GET http://localhost:8080/api/sunat/ruc/201
```

**Respuesta esperada (400 Bad Request):**
```json
{
  "message": "RUC debe tener exactamente 11 dígitos"
}
```

**Efecto en BD:** Se guarda en `consulta_auditoria` con `resultado=ERROR` y `provider_status_code=400`.

---

### 5. RUC inválido — rechazado por el proveedor

```
GET http://localhost:8080/api/sunat/ruc/00000000000
```

**Respuesta esperada (400 Bad Request):**
```json
{
  "message": "ruc no valido"
}
```

**Efecto en BD:** Se guarda en `consulta_auditoria` con `resultado=ERROR` y `provider_status_code=422`.

---

## Evidencia de pruebas

> Se adjunta el documento **`evidencia/CONSULTA Y REGISTRO SUNAT.docx`** con capturas de pantalla de los endpoints ejecutados en Postman, incluyendo las respuestas HTTP y los registros guardados en la base de datos PostgreSQL.

### Prueba 1 — RUC válido (SUCCESS)

**Request:**
```
GET http://localhost:8080/api/sunat/ruc/20117592899
```

**Resultado:**
- HTTP `200 OK` con datos completos del contribuyente
- Registro creado en tabla `company` con datos del RUC
- Registro creado en tabla `consulta` con `resultado = SUCCESS` y `provider_status_code = 200`
- En segunda consulta dentro de 10 minutos: responde desde caché (`mensaje_error = "cache"`)

---

### Prueba 2 — RUC inválido (ERROR)

**Request:**
```
GET http://localhost:8080/api/sunat/ruc/00000000000
```

**Resultado:**
- HTTP `400 Bad Request` con mensaje `"ruc no valido"`
- Registro creado en tabla `consulta_auditoria` con `resultado = ERROR` y `provider_status_code = 422`
- La tabla `company` y `consulta` no se ven afectadas (integridad referencial preservada)

---

## Lógica de negocio destacada

### Caché de 10 minutos
Si un RUC ya fue consultado con éxito en los últimos 10 minutos, el sistema responde desde la base de datos sin llamar al proveedor externo, registrando la consulta con `mensaje_error = "cache"`.

### Auditoría de errores en tabla separada
Los errores se persisten en `consulta_auditoria` usando `@Transactional(propagation = REQUIRES_NEW)`, garantizando que el registro de error se guarda aunque la transacción principal haga rollback. Esto preserva la integridad referencial entre `company` y `consulta`.

### Enums con fallback
Los campos `estado` y `condicion` usan enums con método `fromString()` que ante un valor desconocido del proveedor retorna `DESCONOCIDO` en lugar de lanzar una excepción.
