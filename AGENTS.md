# AGENTS.md — Backend Restaurante

API REST para gestión de mesas, productos y comandas de un restaurante.

## Stack

| Pieza | Versión / detalle |
|---|---|
| Java | OpenJDK 17 (Temurin) — `JAVA_HOME` ya configurado |
| Spring Boot | 4.2.1 |
| Build | Maven **vía wrapper** (`./mvnw`) — NO hay `mvn` global |
| Persistencia | Spring Data JPA + Hibernate |
| Base de datos | SQLite local (`restaurant.db` en la raíz) |
| Paquete base | `com.herdr.restaurant` |
| Puerto | 8080 |

## Reglas no negociables

1. **`API-CONTRACT.md` es la fuente de verdad.** Rutas, nombres de campos, códigos de
   estado y datos del seed salen de ahí. No lo modifiques: si algo no cierra, frená y preguntá.
2. **Siempre `./mvnw`**, nunca `mvn`. No está instalado globalmente.
3. **No subas `restaurant.db`** — ya está en `.gitignore`. La base se regenera sola.
4. **No toques `front/`.** Otro agente trabaja ahí en paralelo.
5. El **total de la comanda lo calcula el backend**. Nunca se confía en lo que manda el cliente.

## Comandos

```bash
./mvnw -q -B compile        # compilar
./mvnw -q -B test           # tests
./mvnw spring-boot:run      # levantar en :8080
```

## Estructura esperada

```
src/main/java/com/herdr/restaurant/
├── BackApplication.java
├── config/          # CorsConfig, DataSeeder
├── domain/          # entidades JPA + enums
├── repository/      # interfaces Spring Data
├── service/         # lógica de negocio y validaciones de estado
├── web/             # @RestController
│   └── dto/         # request/response, nunca exponer entidades directo
└── web/error/       # @RestControllerAdvice con la forma de error del contrato
```

## Convenciones

- **Los controllers no exponen entidades JPA.** Siempre DTOs.
- Validación de entrada con `jakarta.validation` (`@Valid`, `@Min`, `@NotNull`).
- Las transiciones de estado inválidas tiran una excepción propia que el
  `@RestControllerAdvice` mapea a `409`.
- CORS: solo `http://localhost:4200`, configurado en `config/CorsConfig.java`.
- `spring.jpa.hibernate.ddl-auto=update` — el esquema lo genera Hibernate, no hay migraciones.

## Cuidado con SQLite

SQLite no tiene tipos estrictos ni buen soporte de `ALTER TABLE`. Si cambiás una entidad
y el esquema queda raro, borrá `restaurant.db` y dejá que se regenere. El dialecto es
`org.hibernate.community.dialect.SQLiteDialect` (viene de `hibernate-community-dialects`).

## Flujo de trabajo

Este proyecto usa **OpenSpec**. La propuesta de cambio vive en `openspec/changes/`.
Leé la spec antes de codear y marcá las tareas en `tasks.md` a medida que avanzás.
