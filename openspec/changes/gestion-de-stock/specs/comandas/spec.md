# Spec Delta

## ADDED Requirements

### Requirement: Descuento de stock al agregar productos

Al crear una comanda con sus items iniciales y al agregar items a una comanda
`ABIERTA`, el sistema DEBE (MUST) descontar del stock de cada producto la cantidad
agregada en ese momento, y registrar por cada producto descontado un movimiento de
stock `CONSUMO` con la cantidad y el stock resultante.

#### Scenario: Crear una comanda descuenta stock

- **WHEN** se crea una comanda con 2 unidades de un producto que tiene stock 24
- **THEN** el sistema responde `201` y el stock del producto queda en 22
- **AND** el historial del producto incluye un movimiento `CONSUMO` con `cantidad` 2 y `stockResultante` 22

#### Scenario: Agregar un item descuenta stock

- **WHEN** se agregan 3 unidades de un producto con stock 10 a una comanda `ABIERTA`
- **THEN** el sistema responde `200` y el stock del producto queda en 7

#### Scenario: Producto repetido en el pedido inicial

- **WHEN** se crea una comanda cuya lista de items pide el mismo producto dos veces, 2 y 3 unidades
- **THEN** el stock del producto se reduce en 5

#### Scenario: Pedir exactamente el stock disponible

- **WHEN** se agregan a una comanda tantas unidades como stock tiene el producto
- **THEN** la operación se acepta y el stock del producto queda en 0

### Requirement: Rechazo todo-o-nada por stock insuficiente

Si en una operación que agrega items la cantidad pedida de algún producto supera su
stock disponible, el sistema DEBE (MUST) responder `409` con el mensaje exacto
`Stock insuficiente de <nombre>: quedan <stock>, pediste <cantidad>` y no aplicar nada
de la operación: ni la comanda, ni ningún item, ni ningún descuento de stock.

#### Scenario: Mensaje exacto del rechazo

- **WHEN** se piden 5 unidades de Coca-Cola y quedan 2
- **THEN** el sistema responde `409` con la forma de error estándar
- **AND** `message` es `Stock insuficiente de Coca-Cola: quedan 2, pediste 5`

#### Scenario: Crear una comanda con un item sin stock suficiente

- **WHEN** se crea una comanda con un producto que tiene stock y otro cuyo stock no alcanza
- **THEN** el sistema responde `409`
- **AND** no se crea la comanda, la mesa no queda con comanda abierta y el stock de ambos productos no cambia
- **AND** no se registra ningún movimiento de stock

#### Scenario: Agregar un item sin stock suficiente

- **WHEN** se agrega a una comanda `ABIERTA` un item cuya cantidad supera el stock del producto
- **THEN** el sistema responde `409`
- **AND** los items y el total de la comanda no cambian y el stock del producto no cambia

#### Scenario: Producto repetido cuya suma supera el stock

- **WHEN** se crea una comanda que pide 3 y 3 unidades del mismo producto que tiene stock 5
- **THEN** el sistema responde `409` con `pediste 6` en el mensaje y no se aplica nada

### Requirement: El stock consumido no se devuelve

Una vez descontado al agregarse a una comanda, el stock NO DEBE (MUST NOT) volver a
modificarse por el ciclo de vida de la comanda o de la mesa: cerrar la comanda no
descuenta de nuevo y liberar la mesa no devuelve unidades.

#### Scenario: Cerrar una comanda no toca el stock

- **WHEN** se cierra una comanda `ABIERTA`
- **THEN** el stock de sus productos queda igual que antes de cerrarla y no se registran movimientos

#### Scenario: Liberar la mesa no devuelve stock

- **WHEN** se libera una mesa cuya comanda ya está `CERRADA`
- **THEN** el stock de los productos consumidos queda igual que antes de liberarla
