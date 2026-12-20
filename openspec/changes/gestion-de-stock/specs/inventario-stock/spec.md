# Spec Delta

## Purpose

Lleva las unidades disponibles de cada producto del catálogo: permite consultarlas,
reponerlas manualmente y auditar cada cambio a través de un historial de movimientos.

## ADDED Requirements

### Requirement: Stock por producto

Cada producto DEBE (MUST) tener un stock: un entero mayor o igual a 0 que indica las
unidades disponibles. El stock nunca queda negativo como resultado de ninguna
operación.

#### Scenario: El stock viaja como entero no negativo

- **WHEN** un cliente lee un producto desde cualquier endpoint que lo devuelve
- **THEN** el producto incluye `stock` como número entero mayor o igual a 0

### Requirement: Consulta del stock

El sistema DEBE (MUST) exponer el listado de productos con su stock y el detalle del
stock de un producto individual. Un producto inexistente responde `404` con la forma
de error estándar.

#### Scenario: Listar el stock de todos los productos

- **WHEN** un cliente pide el listado de stock sin filtros
- **THEN** el sistema responde `200` con todos los productos
- **AND** cada producto incluye `id`, `nombre`, `categoria`, `precio` y `stock`

#### Scenario: Consultar el stock de un producto existente

- **WHEN** un cliente pide el stock de un producto que existe
- **THEN** el sistema responde `200` con ese producto y su `stock` actual

#### Scenario: Consultar el stock de un producto inexistente

- **WHEN** un cliente pide el stock de un producto cuyo identificador no existe
- **THEN** el sistema responde `404` con la forma de error estándar

### Requirement: Filtros del listado de stock

El listado de stock DEBE (MUST) aceptar un filtro opcional por categoría y otro por
productos sin stock. Los filtros se combinan entre sí. Una categoría desconocida se
rechaza con `400`.

#### Scenario: Filtrar el stock por categoría

- **WHEN** un cliente pide el listado de stock filtrando por la categoría `BEBIDA`
- **THEN** el sistema responde `200` solo con productos de categoría `BEBIDA`

#### Scenario: Filtrar solo los productos sin stock

- **WHEN** un cliente pide el listado de stock con `soloSinStock=true`
- **THEN** el sistema responde `200` solo con los productos cuyo `stock` es 0

#### Scenario: Combinar categoría y sin stock

- **WHEN** un cliente pide el listado de stock con la categoría `COMIDA` y `soloSinStock=true`
- **THEN** el sistema responde `200` solo con comidas cuyo `stock` es 0

#### Scenario: Filtrar el stock por una categoría inexistente

- **WHEN** un cliente filtra el listado de stock por un valor que no es una categoría conocida
- **THEN** el sistema responde `400` con la forma de error estándar

### Requirement: Reposición manual de stock

El sistema DEBE (MUST) permitir reponer stock de un producto indicando una cantidad
entera de al menos 1. La reposición suma esa cantidad al stock actual, registra un
movimiento `INGRESO` y devuelve el producto con su stock actualizado.

#### Scenario: Reponer stock de un producto

- **WHEN** se repone un producto con stock 24 indicando una cantidad de 12
- **THEN** el sistema responde `200` con el producto y `stock` 36

#### Scenario: Reponer con una cantidad inválida

- **WHEN** se intenta reponer un producto con una cantidad ausente, 0, negativa o no entera
- **THEN** el sistema responde `400` y el stock del producto no cambia

#### Scenario: Reponer un producto inexistente

- **WHEN** se intenta reponer un producto cuyo identificador no existe
- **THEN** el sistema responde `404`

### Requirement: Historial de movimientos de stock

Cada cambio de stock DEBE (MUST) quedar registrado como un movimiento con `id`,
`productoId`, `nombreProducto`, `tipo` (`INGRESO` o `CONSUMO`), `cantidad` siempre
positiva, `stockResultante` posterior al cambio y `fecha` en ISO-8601 UTC. El
historial de un producto se devuelve con los movimientos más recientes primero.

#### Scenario: Movimiento generado por una reposición

- **WHEN** se repone 12 unidades de un producto que tenía 12
- **THEN** su historial incluye un movimiento `INGRESO` con `cantidad` 12 y `stockResultante` 24

#### Scenario: Historial ordenado del más reciente al más antiguo

- **WHEN** un producto tuvo una reposición y luego un consumo
- **THEN** el historial devuelve primero el `CONSUMO` y después el `INGRESO`

#### Scenario: Historial de un producto inexistente

- **WHEN** un cliente pide los movimientos de un producto cuyo identificador no existe
- **THEN** el sistema responde `404`

#### Scenario: Producto sin movimientos

- **WHEN** un cliente pide los movimientos de un producto que nunca cambió de stock
- **THEN** el sistema responde `200` con una lista vacía
