# Tasks

## 1. Dominio y persistencia del stock

- [x] 1.1 Agregar `stock` (columna nullable, getter que normaliza `null` a 0) y los métodos `descontarStock`/`ingresarStock` con invariante `stock >= 0` a `Producto`, y verificar con `./mvnw -q -B compile`
- [x] 1.2 Crear el enum `TipoMovimiento` (`INGRESO`, `CONSUMO`) y la entidad `MovimientoStock` (producto, tipo, cantidad, stockResultante, fecha) y verificar que compila
- [x] 1.3 Crear `MovimientoStockRepository` (historial por producto ordenado por `fecha DESC, id DESC`) y sumar a `ProductoRepository` los finders por stock y por categoría+stock; verificar que el contexto levanta con `./mvnw -q -B test`

## 2. Catálogo con stock y seed

- [x] 2.1 Agregar `stock` a `ProductoResponse` y al `DtoMapper`, y verificar en un test que `GET /api/productos` trae `stock` en cada producto
- [x] 2.2 Extender `DataSeeder` con el stock inicial del contrato (24, 24, 12, 10, 8, 6) para base vacía y para productos con `stock` nulo, sin pisar valores existentes; verificar con un test que re-ejecutar el seeder no cambia un stock modificado
- [x] 2.3 Ajustar el `@BeforeEach` de los tests de integración para restaurar el stock del seed y borrar movimientos, y verificar que los 17 tests v1 siguen pasando en dos corridas seguidas

## 3. Endpoints de stock

- [x] 3.1 Crear `MovimientoStockResponse`, `IngresoStockRequest` (`@NotNull @Min(1)`) y desactivar la coerción float→int de Jackson; verificar que compila
- [x] 3.2 Implementar `StockService` (listar con filtros `categoria`/`soloSinStock`, obtener, ingresar con movimiento `INGRESO`, historial, y `consumir` con verificación previa de todos los productos) y verificar que compila
- [x] 3.3 Implementar `StockController` con `GET /api/stock`, `GET /api/stock/{id}`, `POST /api/stock/{id}/ingreso` y `GET /api/stock/{id}/movimientos`, y verificar con tests de integración: ingreso suma y registra `INGRESO`, cantidad 0/ausente/decimal → 400, producto inexistente → 404 en los tres endpoints, filtros por categoría, `soloSinStock` y combinados, categoría inválida → 400, historial más reciente primero

## 4. Descuento de stock en comandas

- [x] 4.1 Crear `StockInsuficienteException` (extiende `EstadoInvalidoException`) con el mensaje exacto del contrato y verificar que compila
- [x] 4.2 Integrar `StockService.consumir` en `ComandaService.crear` y `agregarItem` agrupando cantidades por producto y validando todo antes de descontar; verificar con tests: crear descuenta y registra `CONSUMO`, agregar item descuenta, producto repetido descuenta la suma, pedir exactamente el stock deja 0
- [x] 4.3 Verificar con tests el todo-o-nada: `409` con mensaje exacto; tras el 409 al crear no existe la comanda, la mesa no tiene comanda abierta, el stock de todos los productos del pedido no cambió y no hay movimientos nuevos; tras el 409 al agregar item la comanda conserva items y total
- [x] 4.4 Verificar con un test que cerrar la comanda y liberar la mesa no cambian el stock ni registran movimientos

## 5. Verificación integral

- [x] 5.1 Correr `./mvnw -B test` con todos los tests en verde (17 v1 + nuevos)
- [x] 5.2 Levantar la app sobre la `restaurant.db` existente y verificar con `curl` la migración (stock del seed en productos v1), los endpoints de stock, el descuento en comandas y el 409 atómico; frenar el proceso y confirmar con `netstat` que el puerto 8080 quedó libre
- [x] 5.3 Correr `openspec validate "gestion-de-stock" --strict` sin errores y verificar que `restaurant.db` no aparece en `git status`

## Workflow follow-up

- Archivar el change cuando el frontend v2 esté integrado y revisado.
