# Design

## Context

Ver `proposal.md` — Why. El esqueleto del proyecto ya existe: Spring Boot 4.2.1 con
`spring-boot-starter-webmvc`, `-data-jpa` y `-validation`, más `sqlite-jdbc` y
`hibernate-community-dialects`. `application.properties` ya apunta a
`jdbc:sqlite:restaurant.db` con `SQLiteDialect` y `ddl-auto=update`. Falta todo el
dominio.

Restricciones que condicionan el diseño:

- **`API-CONTRACT.md` es inmutable** y lo comparte el frontend Angular. Rutas,
  nombres de campos, códigos de estado y datos del seed salen de ahí.
- **SQLite monoarchivo**: un solo escritor a la vez, sin `ALTER TABLE` decente y sin
  tipado estricto. No hay migraciones; el esquema lo genera Hibernate.
- El backend corre local en `:8080` y el front en `:4200`, así que hace falta CORS.

## Goals / Non-Goals

**Goals:**

- Implementar el contrato tal cual, con DTOs propios en el borde HTTP para que el
  modelo JPA pueda cambiar sin romper al frontend.
- Concentrar las reglas de estado (mesa ocupada, comanda cerrada) en la capa de
  servicio, con un único punto de traducción a códigos HTTP.
- Que el proyecto arranque con datos útiles sin pasos manuales.

**Non-Goals:**

- Autenticación, usuarios o roles.
- Alta/edición/baja de mesas y productos (el catálogo es de solo lectura).
- Concurrencia real, bloqueo optimista o multi-instancia.
- Historial de precios: el item guarda el precio vigente al momento de agregarse,
  pero no se versiona el catálogo.
- Pagos, propinas, descuentos e impuestos.

## Decisions

### Capas: `web` → `service` → `repository` → `domain`

Los controllers solo mapean HTTP y delegan; toda la regla de negocio vive en
`service`. Alternativa descartada: lógica en los controllers — más corto, pero deja
las validaciones de estado desparramadas y sin un lugar donde testearlas aparte.

### DTOs explícitos, nunca entidades en la respuesta

Cada recurso tiene su `...Response` y sus `...Request`, armados con `record`s de
Java 17 y mapeados a mano en un `mapper` estático dentro del paquete `dto`. Evita
exponer relaciones JPA perezosas (que con `open-in-view=false` explotarían al
serializar) y evita que un rename de campo en la entidad llegue al front.
Alternativas: MapStruct (dependencia nueva para 4 mapeos) o `@JsonIgnore` sobre las
entidades (acopla la API al modelo). Descartadas por desproporcionadas.

### Jerarquía de excepciones propia

- `RecursoNoEncontradoException` → `404`
- `EstadoInvalidoException` → `409`
- `jakarta.validation` / `HttpMessageNotReadableException` / enum inválido → `400`

Un único `@RestControllerAdvice` en `web/error` arma el cuerpo
`{ timestamp, status, error, message, path }` para todos los casos, así la forma de
error no se repite en cada handler. El `timestamp` se emite en ISO-8601 UTC con
`Instant`.

### `comandaAbiertaId` se deriva, no se persiste

`Mesa` no guarda una FK a su comanda abierta: el mapper consulta por la comanda
`ABIERTA` de esa mesa. Mantener una FK bidireccional obligaría a sincronizarla en
cada cerrar/liberar y abre la puerta a estados inconsistentes. El costo es una
consulta extra por mesa al listar; con 6 mesas es irrelevante.

### Relación `Comanda` → `ComandaItem` por composición

`@OneToMany(mappedBy = "comanda", cascade = ALL, orphanRemoval = true)` con fetch
`LAZY` y carga explícita en los métodos de servicio (todos `@Transactional`). El
item es parte de la comanda y no se accede por fuera, así que no tiene repositorio
propio.

### Precio y total: `BigDecimal` adentro, `number` afuera

El dinero se calcula y se persiste con `BigDecimal` (`precio`, `precioUnitario`,
`subtotal`, `total`) para no arrastrar el error de redondeo del binario flotante. En
el borde HTTP el DTO lo expone como `double`, que Jackson serializa como número JSON
sin ceros de relleno (`1500.0`, `11500.0`), exactamente como los ejemplos del
contrato; un `BigDecimal` con escala fija saldría como `1500.00`. La conversión vive
solo en `DtoMapper`, así que ninguna cuenta se hace en punto flotante.

El total de la comanda se recalcula de cero sumando subtotales cada vez que la
comanda cambia: barato con pocos items y no deja que un total guardado quede
desfasado. El total se persiste igualmente para que la comanda cerrada tenga su
valor histórico.

### Acumulación de items

Al agregar un producto, el servicio busca primero un item existente de ese producto
en la comanda y le suma la cantidad; solo crea un item nuevo si no estaba. La misma
rutina se usa al crear la comanda, con lo que un pedido inicial que repite producto
también queda consolidado. Alternativa descartada: una unique constraint
`(comanda_id, producto_id)` delegando en la base — con SQLite y `ddl-auto=update` el
índice no es confiable, y el error de la base llegaría como `500` en vez de aplicar
la regla.

### Seeder idempotente por conteo

`DataSeeder` implementa `ApplicationRunner` y carga mesas y productos solo si el
`count()` de cada repositorio da 0, evaluado por separado para cada uno. Alternativa
descartada: `data.sql` — no es condicional y duplicaría filas en cada arranque con
`ddl-auto=update`.

### CORS acotado a `localhost:4200`

`WebMvcConfigurer` en `config/CorsConfig` sobre `/api/**`, con los métodos que usa el
contrato. Se prefiere la config global a `@CrossOrigin` por controller para que el
origen permitido esté en un solo archivo.

### Tests de integración por HTTP, no unitarios de servicio

`@SpringBootTest` + `MockMvc` sobre el stack completo, porque lo que hay que
garantizar es el contrato (rutas, campos, status), no el interior de los servicios.
Los tests corren contra una base SQLite propia (`build/test.db` vía
`@TestPropertySource`) para no pisar la base de desarrollo, y limpian las tablas
antes de cada caso dejando el seed en su estado inicial.

## Risks / Trade-offs

- **SQLite y `ddl-auto=update` degeneran el esquema** al cambiar entidades →
  documentado en `AGENTS.md`: borrar `restaurant.db` y dejar que se regenere. Es
  aceptable porque no hay datos de producción.
- **Carrera al ocupar una mesa o abrir dos comandas en paralelo**: la validación es
  read-then-write sin bloqueo, así que dos pedidos simultáneos podrían colarse → en
  un salón de 6 mesas con un solo frontend el riesgo es teórico; si hiciera falta,
  se agrega bloqueo optimista con `@Version`.
- **`comandaAbiertaId` derivado hace N+1 consultas** al listar mesas → irrelevante
  con 6 mesas; si crece, se resuelve con una sola query agrupada.
- **El precio se congela en el item**: cambiar el catálogo no reprecia comandas
  abiertas. Es lo deseable para una comanda cerrada, pero puede sorprender en una
  abierta.
- **`BigDecimal` sobre SQLite**: la base guarda números sin tipado estricto, así que
  la escala depende de lo que escriba Hibernate. Como el JSON se emite desde un
  `double`, la salida queda estable igual; el riesgo real aparecería solo con montos
  por encima de la precisión de un `double`, muy lejos de los precios de un menú.

## Migration Plan

No hay datos previos ni consumidores en producción. El despliegue es local:
`./mvnw spring-boot:run` crea el esquema y siembra los datos en el primer arranque.
Rollback = borrar `restaurant.db` y volver a arrancar.
