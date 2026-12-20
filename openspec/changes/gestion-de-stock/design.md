# Design

## Context

Ver `proposal.md` (Why) y los specs del change para los requisitos. Estado de partida:

- `Producto` es una entidad JPA sin stock; `ComandaService` crea comandas y agrega
  items dentro de métodos `@Transactional`, acumulando cantidades por producto vía
  `Comanda.agregarProducto`.
- El esquema lo genera Hibernate con `ddl-auto=update` sobre SQLite. Ya existen bases
  `restaurant.db` de v1 con la tabla `producto` poblada y sin columna `stock`.
- Errores: `EstadoInvalidoException` → `409`, `RecursoNoEncontradoException` → `404`,
  validación de entrada → `400`, todos con la forma `{ timestamp, status, error, message, path }`.

## Goals / Non-Goals

**Goals:**

- Descuento de stock atómico: una operación que agrega items descuenta todo o nada.
- Migración transparente de una base v1 existente, sin borrar `restaurant.db`.
- Reusar la forma de error y las excepciones existentes.

**Non-Goals:**

- Devoluciones, cancelaciones o ajustes negativos manuales de stock.
- Control de concurrencia distribuido; SQLite serializa las escrituras.
- Paginación del historial de movimientos.

## Decisions

### 1. `stock` como columna de `Producto`, no como tabla aparte

El stock es un atributo 1:1 del producto y el contrato lo expone dentro de
`Producto`. Una tabla `stock` separada sumaría un join sin beneficio.
*Alternativa descartada*: calcular el stock como suma de movimientos — exacto pero
caro en cada lectura y frágil ante una base v1 sin historial.

### 2. Columna nullable en la base, entero no negativo en el dominio

SQLite no admite `ALTER TABLE ADD COLUMN ... NOT NULL` sin default, que es lo que
Hibernate generaría sobre una base v1. La columna `stock` se declara nullable y el
getter de la entidad normaliza `null` a 0. `DataSeeder` completa los `null` con el
stock inicial del contrato (por nombre de producto; 0 si no figura) y nunca toca un
valor ya cargado. Así se cumple "no se pisa el stock" y una base v1 queda con el
stock inicial en vez de 0.
*Alternativa descartada*: `columnDefinition = "integer not null default 0"` — dejaría
todos los productos v1 sin stock, bloqueando todas las comandas tras actualizar.

### 3. Validar todo, después descontar (en una sola transacción)

En `crear` y `agregarItem` el servicio:

1. resuelve mesa/comanda y productos (404 y 409 de estado como hoy);
2. agrupa las cantidades pedidas por producto (un producto repetido en el pedido
   inicial se valida por la suma);
3. verifica **todos** los productos contra su stock y, ante el primero que no
   alcance, lanza `StockInsuficienteException` sin haber modificado nada;
4. recién entonces descuenta, registra un `MovimientoStock` `CONSUMO` por producto y
   agrega los items a la comanda.

Todo corre dentro del `@Transactional` existente, así que si algo falla después del
paso 3 el rollback deshace también los descuentos. La verificación previa evita
depender solo del rollback y hace obvio el todo-o-nada al leer el código.
`StockInsuficienteException` extiende `EstadoInvalidoException`, por lo que el
handler existente la mapea a `409` sin cambios; el mensaje se arma con el formato
exacto del contrato.

### 4. Lógica de stock en la entidad + `StockService`

`Producto.descontarStock(int)` / `Producto.ingresarStock(int)` encapsulan el
invariante `stock >= 0` (lanzan si se violara). `StockService` concentra consulta,
filtros, ingreso, historial y la operación `consumir(Map<Producto,Integer>)` que usa
`ComandaService`, para que el registro de movimientos viva en un solo lugar.

### 5. `MovimientoStock` como entidad propia, sin relación con `Comanda`

Campos: `id`, `producto` (`@ManyToOne`), `tipo` (`TipoMovimiento` como `STRING`),
`cantidad` (positiva), `stockResultante`, `fecha` (`Instant`). No referencia a la
comanda: el contrato no lo expone y una FK a `comanda` complicaría el borrado de
comandas (tests). Historial ordenado por `fecha DESC, id DESC` para desempatar
movimientos del mismo instante.

### 6. Un movimiento `CONSUMO` por producto y operación

Si el pedido inicial repite un producto, se genera un único `CONSUMO` con la suma,
consistente con la acumulación de items (un producto = una fila).

### 7. Endpoints de stock en un `StockController` propio

`/api/stock` devuelve `ProductoResponse` (ahora con `stock`), igual que
`/api/productos`. `soloSinStock` es `Boolean` opcional; `false` o ausente no filtra.
El filtrado se hace con finders de Spring Data (`findByStock`,
`findByCategoriaAndStock`). No hace falta tratar `stock IS NULL` como sin stock
porque el seeder normaliza los `null` al arrancar.

### 8. `cantidad` del ingreso estricta

`IngresoStockRequest(@NotNull @Min(1) Integer cantidad)`. Para que un decimal como
`1.5` responda `400` y no se trunque a 1, se desactiva la coerción float→int de
Jackson (`spring.jackson.deserialization.accept-float-as-int=false`), lo que también
endurece la `cantidad` de los items de comanda.

## Risks / Trade-offs

- [Dos mozos descuentan el mismo producto a la vez] → SQLite toma un lock de
  escritura por base; la segunda transacción que intente escribir recibe
  `SQLITE_BUSY` y falla en lugar de producir un descuento perdido. Es un `500` y no
  un `409` limpio; aceptable para un solo local. Si hiciera falta, se agrega
  `@Version` a `Producto`.
- [`stock` nullable en el esquema] → el invariante lo garantizan la entidad y el
  seeder; la base por sí sola no lo impone.
- [Tests de integración comparten `target/test.db` entre corridas] → el
  `@BeforeEach` restaura el stock del seed y borra los movimientos, para que los
  tests v1 que consumen productos no agoten el stock en corridas sucesivas.

## Migration Plan

1. Al arrancar sobre una base v1, Hibernate agrega `producto.stock` (nullable) y crea
   `movimiento_stock`.
2. `DataSeeder` completa el stock de los productos con `stock` nulo usando la tabla
   del contrato.
3. Rollback: volver a la versión v1 ignora la columna y la tabla nuevas; no hay
   borrado de datos.
