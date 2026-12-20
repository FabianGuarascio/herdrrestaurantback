# comandas Specification

## Purpose

Representa el pedido de una mesa: los items que la mesa consumió, el total a cobrar
y el ciclo de vida del pedido desde que se abre hasta que se cierra.

## Requirements

### Requirement: Crear una comanda para una mesa

El sistema DEBE (MUST) permitir abrir una comanda sobre una mesa existente con al menos un
item. La comanda nace en estado `ABIERTA`, registra el momento de creación y queda
asociada a la mesa.

#### Scenario: Crear una comanda con items

- **WHEN** se crea una comanda para una mesa con una lista de items válida
- **THEN** el sistema responde `201` con la comanda en estado `ABIERTA`
- **AND** la comanda incluye `id`, `mesaId`, `items`, `total` y `creadaEn`

#### Scenario: Crear una comanda para una mesa inexistente

- **WHEN** se crea una comanda indicando una mesa que no existe
- **THEN** el sistema responde `404` y no se crea ninguna comanda

#### Scenario: Crear una comanda con un producto inexistente

- **WHEN** se crea una comanda con un item cuyo producto no existe
- **THEN** el sistema responde `404` y no se crea ninguna comanda

### Requirement: Una sola comanda abierta por mesa

Una mesa DEBE (MUST) tener como máximo una comanda `ABIERTA` a la vez. Mientras exista una
comanda abierta, cualquier intento de abrir otra sobre la misma mesa se rechaza por
conflicto de estado.

#### Scenario: Segunda comanda sobre una mesa con comanda abierta

- **WHEN** se intenta crear una comanda para una mesa que ya tiene una comanda `ABIERTA`
- **THEN** el sistema responde `409` y la comanda existente queda intacta

#### Scenario: Nueva comanda tras cerrar la anterior

- **WHEN** se crea una comanda para una mesa cuya comanda anterior está `CERRADA`
- **THEN** el sistema responde `201` con una comanda nueva en estado `ABIERTA`

### Requirement: Validación de los items del pedido

Los items de un pedido DEBEN (MUST) referirse a un producto y llevar una cantidad de al
menos 1. Una lista de items vacía o ausente, una cantidad menor a 1 o un producto
sin identificar se rechazan como error de validación y no alteran la comanda.

#### Scenario: Comanda sin items

- **WHEN** se intenta crear una comanda con la lista de items vacía
- **THEN** el sistema responde `400` y no se crea ninguna comanda

#### Scenario: Cantidad menor a uno

- **WHEN** se intenta crear o ampliar una comanda con un item de cantidad 0 o negativa
- **THEN** el sistema responde `400` y la comanda no se modifica

#### Scenario: Item sin producto

- **WHEN** se intenta crear o ampliar una comanda con un item sin identificador de producto
- **THEN** el sistema responde `400`

### Requirement: Agregar items a una comanda abierta

El sistema DEBE (MUST) permitir sumar productos a una comanda que está `ABIERTA` y
devolver la comanda completa actualizada.

#### Scenario: Agregar un producto nuevo a la comanda

- **WHEN** se agrega a una comanda `ABIERTA` un producto que todavía no figura en ella
- **THEN** el sistema responde `200` con un item nuevo para ese producto

#### Scenario: Agregar un item a una comanda inexistente

- **WHEN** se intenta agregar un item a una comanda cuyo identificador no existe
- **THEN** el sistema responde `404`

### Requirement: Acumulación de cantidades por producto

Un producto DEBE (MUST) aparecer una sola vez en una comanda. Al agregar un producto que
ya figura en ella, la cantidad se suma al item existente en lugar de crear una fila
nueva, y el subtotal de ese item se recalcula.

#### Scenario: Agregar un producto ya presente en la comanda

- **WHEN** se agrega a la comanda un producto que ya tiene un item con cantidad 2 y se piden 3 unidades más
- **THEN** la comanda sigue teniendo un único item para ese producto, con cantidad 5

#### Scenario: Producto repetido dentro del mismo pedido inicial

- **WHEN** se crea una comanda cuya lista de items repite el mismo producto
- **THEN** la comanda resultante tiene un solo item para ese producto con la suma de las cantidades

### Requirement: El total lo calcula el servidor

El sistema DEBE (MUST) calcular el subtotal de cada item como precio unitario por cantidad
y el total de la comanda como la suma de los subtotales. El precio unitario se toma
del catálogo al momento de agregar el item. Cualquier total o precio enviado por el
cliente se ignora.

#### Scenario: Total de una comanda con varios items

- **WHEN** una comanda tiene 2 unidades de un producto de 1500.0 y 1 de un producto de 8500.0
- **THEN** los subtotales son 3000.0 y 8500.0
- **AND** el total de la comanda es 11500.0

#### Scenario: El cliente envía un total propio

- **WHEN** un cliente crea una comanda incluyendo un total o un precio arbitrario
- **THEN** el sistema ignora esos valores y responde con el total calculado a partir del catálogo

#### Scenario: El total se actualiza al agregar items

- **WHEN** se agrega un item a una comanda `ABIERTA`
- **THEN** la respuesta trae el total recalculado incluyendo el item agregado

### Requirement: Cerrar una comanda

El sistema DEBE (MUST) permitir cerrar una comanda `ABIERTA`, dejándola en estado
`CERRADA`. Una comanda `CERRADA` es definitiva: no se vuelve a cerrar ni admite
items nuevos.

#### Scenario: Cerrar una comanda abierta

- **WHEN** se cierra una comanda que está `ABIERTA`
- **THEN** el sistema responde `200` con la comanda en estado `CERRADA` y su total final

#### Scenario: Cerrar una comanda ya cerrada

- **WHEN** se intenta cerrar una comanda que ya está `CERRADA`
- **THEN** el sistema responde `409`

#### Scenario: Agregar items a una comanda cerrada

- **WHEN** se intenta agregar un item a una comanda `CERRADA`
- **THEN** el sistema responde `409` y la comanda no se modifica

### Requirement: Consulta de comandas

El sistema DEBE (MUST) exponer el listado de comandas y el detalle de una comanda
individual, permitiendo filtrar el listado por mesa y por estado.

#### Scenario: Listar todas las comandas

- **WHEN** un cliente pide el listado de comandas sin filtros
- **THEN** el sistema responde `200` con todas las comandas y sus items

#### Scenario: Filtrar comandas por mesa y estado

- **WHEN** un cliente pide las comandas filtrando por una mesa y por el estado `ABIERTA`
- **THEN** el sistema responde `200` solo con las comandas `ABIERTA` de esa mesa

#### Scenario: Consultar una comanda inexistente

- **WHEN** un cliente pide una comanda por un identificador que no existe
- **THEN** el sistema responde `404`

### Requirement: Forma uniforme de error

Toda respuesta de error DEBE (MUST) usar la misma forma, con `timestamp`, `status`,
`error`, `message` y `path`. El código es `400` para validación de entrada, `404`
para recursos inexistentes y `409` para estados inválidos para la operación.

#### Scenario: Cuerpo de un error de conflicto

- **WHEN** una operación se rechaza por estado inválido
- **THEN** la respuesta tiene status `409` y un cuerpo con `timestamp`, `status`, `error`, `message` y `path`
- **AND** `path` es la ruta solicitada y `message` explica el motivo

#### Scenario: Cuerpo de un error de recurso inexistente

- **WHEN** una operación se rechaza porque el recurso no existe
- **THEN** la respuesta tiene status `404` y la misma estructura de campos
