# gestion-mesas Specification

## Purpose

Representa el estado del salón: qué mesas existen, cuál es su capacidad, si están
libres u ocupadas y cuántos comensales hay sentados en cada una.

## Requirements

### Requirement: Inventario de mesas consultable

El sistema DEBE (MUST) exponer el inventario completo de mesas y el detalle de una mesa
individual. Cada mesa expone su identificador, número, capacidad, estado
(`LIBRE` u `OCUPADA`), cantidad de comensales y el identificador de su comanda
abierta si tiene una.

#### Scenario: Listar todas las mesas

- **WHEN** un cliente pide el listado de mesas
- **THEN** el sistema responde `200` con todas las mesas del salón
- **AND** cada mesa incluye `id`, `numero`, `capacidad`, `estado`, `comensales` y `comandaAbiertaId`

#### Scenario: Consultar una mesa existente

- **WHEN** un cliente pide la mesa por un identificador que existe
- **THEN** el sistema responde `200` con los datos de esa mesa

#### Scenario: Consultar una mesa inexistente

- **WHEN** un cliente pide una mesa por un identificador que no existe
- **THEN** el sistema responde `404` con la forma de error estándar

### Requirement: Ocupar una mesa libre

El sistema DEBE (MUST) permitir ocupar una mesa que está `LIBRE` indicando cuántos
comensales se sientan. Al ocuparla, la mesa pasa a `OCUPADA` y registra esa
cantidad de comensales.

#### Scenario: Ocupar una mesa libre

- **WHEN** se ocupa una mesa `LIBRE` con una cantidad de comensales válida
- **THEN** el sistema responde `200` con la mesa en estado `OCUPADA`
- **AND** `comensales` refleja la cantidad indicada

#### Scenario: Ocupar una mesa que ya está ocupada

- **WHEN** se intenta ocupar una mesa que ya está `OCUPADA`
- **THEN** el sistema responde `409` y el estado de la mesa no cambia

#### Scenario: Ocupar una mesa inexistente

- **WHEN** se intenta ocupar una mesa cuyo identificador no existe
- **THEN** el sistema responde `404`

### Requirement: Comensales acotados a la capacidad

La cantidad de comensales al ocupar una mesa DEBE (MUST) ser al menos 1 y no superar la
capacidad de esa mesa. Un valor fuera de ese rango, ausente o no numérico se
rechaza como error de validación y no modifica la mesa.

#### Scenario: Comensales por debajo del mínimo

- **WHEN** se intenta ocupar una mesa con 0 comensales o menos
- **THEN** el sistema responde `400` y la mesa sigue `LIBRE`

#### Scenario: Comensales por encima de la capacidad

- **WHEN** se intenta ocupar una mesa de capacidad 2 con 3 comensales
- **THEN** el sistema responde `400` y la mesa sigue `LIBRE`

#### Scenario: Cantidad de comensales ausente

- **WHEN** se intenta ocupar una mesa sin informar `comensales`
- **THEN** el sistema responde `400`

### Requirement: Liberar una mesa sin comanda abierta

El sistema DEBE (MUST) permitir liberar una mesa `OCUPADA` que no tiene ninguna comanda
`ABIERTA`. Al liberarla, la mesa vuelve a `LIBRE` y sus comensales quedan en 0.

#### Scenario: Liberar una mesa ocupada sin comanda abierta

- **WHEN** se libera una mesa `OCUPADA` cuya comanda está `CERRADA` o que nunca tuvo comanda
- **THEN** el sistema responde `200` con la mesa en estado `LIBRE`
- **AND** `comensales` es 0 y `comandaAbiertaId` es nulo

#### Scenario: Liberar una mesa con comanda abierta

- **WHEN** se intenta liberar una mesa que tiene una comanda `ABIERTA`
- **THEN** el sistema responde `409` y la mesa sigue `OCUPADA`

#### Scenario: Liberar una mesa ya libre

- **WHEN** se intenta liberar una mesa que ya está `LIBRE`
- **THEN** el sistema responde `409`

### Requirement: Salón precargado al arrancar

Cuando la base de datos está vacía, el sistema DEBE (MUST) precargar 6 mesas en estado
`LIBRE` con las capacidades 2, 2, 4, 4, 6 y 6 para los números 1 a 6. Si ya hay
mesas cargadas, no se duplican ni se sobrescriben.

#### Scenario: Primer arranque con base vacía

- **WHEN** el sistema arranca sin mesas en la base
- **THEN** quedan 6 mesas numeradas de 1 a 6, todas `LIBRE` y con 0 comensales

#### Scenario: Arranque posterior con datos existentes

- **WHEN** el sistema arranca y ya hay mesas en la base
- **THEN** no se agregan mesas nuevas y el estado de ocupación existente se conserva
