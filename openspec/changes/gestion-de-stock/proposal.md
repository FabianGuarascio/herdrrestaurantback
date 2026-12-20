# Proposal

## Why

Hoy el salón puede pedir cualquier cantidad de cualquier producto aunque no quede
nada en la cocina o en la heladera: el mozo se entera recién cuando va a buscarlo.
La sección `# v2 — Stock` de `API-CONTRACT.md` define cómo llevar las unidades
disponibles por producto, reponerlas y descontarlas en el momento en que entran a
una comanda, rechazando los pedidos que no se pueden cumplir.

## What Changes

- **BREAKING**: `Producto` expone un campo nuevo `stock` (entero >= 0) en todas las
  respuestas que lo incluyen, empezando por `GET /api/productos`. Un producto con
  `stock: 0` se sigue listando.
- Nuevo recurso de stock: `GET /api/stock` (con `?categoria=` y `?soloSinStock=true`),
  `GET /api/stock/{productoId}`, `POST /api/stock/{productoId}/ingreso` y
  `GET /api/stock/{productoId}/movimientos`.
- Nuevo modelo `MovimientoStock` (`INGRESO` | `CONSUMO`) que registra cada cambio de
  stock con la cantidad y el stock resultante; se consulta más reciente primero.
- `POST /api/comandas` y `POST /api/comandas/{id}/items` descuentan stock al agregar
  productos. Si algún producto no alcanza responden `409` con el mensaje
  `Stock insuficiente de <nombre>: quedan <n>, pediste <m>` y la operación no aplica
  nada (ni comanda, ni items, ni descuentos).
- Cerrar una comanda y liberar una mesa no tocan el stock. No hay devoluciones.
- El seed carga un stock inicial por producto sin pisar el stock de una base que ya
  tiene productos.

## Capabilities

### New Capabilities

- `inventario-stock`: unidades disponibles por producto, consulta y filtrado del
  stock, reposición manual (ingreso) e historial de movimientos de stock.

### Modified Capabilities

- `catalogo-productos`: el producto del catálogo pasa a exponer `stock` y los
  productos sin stock siguen visibles; el seed precarga el stock inicial sin
  sobrescribir el de una base existente.
- `comandas`: crear una comanda y agregar items pasan a descontar stock, con rechazo
  `409` todo-o-nada cuando el stock no alcanza; cerrar una comanda no afecta el stock.

## Impact

- **API**: `ProductoResponse` suma `stock` (cambio visible para el front, ya
  acordado en el contrato v2). Nuevo controller bajo `/api/stock`. Nuevo `409` en
  los dos endpoints de comandas que agregan items.
- **Código**: entidad `Producto` (campo `stock`), nueva entidad `MovimientoStock` y
  enum `TipoMovimiento`, nuevo repositorio y servicio de stock, cambios en
  `ComandaService` y `DataSeeder`.
- **Persistencia**: columna nueva `producto.stock` y tabla `movimiento_stock`,
  generadas por Hibernate (`ddl-auto=update`) sobre SQLite. Las bases v1 existentes
  deben migrar sin borrar `restaurant.db`.
- **Sin dependencias nuevas.**
