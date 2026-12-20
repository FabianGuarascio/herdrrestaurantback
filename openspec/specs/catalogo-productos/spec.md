# catalogo-productos Specification

## Purpose

Define los productos que el salón puede pedir: su nombre, la categoría a la que
pertenecen y el precio vigente con el que se valorizan las comandas.

## Requirements

### Requirement: Catálogo de productos consultable

El sistema DEBE (MUST) exponer el listado de productos disponibles. Cada producto expone
su identificador, nombre, categoría (`BEBIDA` o `COMIDA`) y precio como número
decimal.

#### Scenario: Listar el catálogo completo

- **WHEN** un cliente pide el listado de productos
- **THEN** el sistema responde `200` con todos los productos
- **AND** cada producto incluye `id`, `nombre`, `categoria` y `precio`

#### Scenario: El precio viaja como número

- **WHEN** un cliente lee un producto del catálogo
- **THEN** `precio` es un número decimal y no una cadena de texto

### Requirement: Filtrado por categoría

El sistema DEBE (MUST) permitir filtrar el catálogo por categoría. Sin filtro se
devuelven todos los productos; con un filtro válido solo los de esa categoría.

#### Scenario: Filtrar por bebidas

- **WHEN** un cliente pide el catálogo filtrando por la categoría `BEBIDA`
- **THEN** el sistema responde `200` solo con productos de categoría `BEBIDA`

#### Scenario: Filtrar por una categoría inexistente

- **WHEN** un cliente filtra el catálogo por un valor que no es una categoría conocida
- **THEN** el sistema responde `400` con la forma de error estándar

### Requirement: Catálogo precargado al arrancar

Cuando la base de datos está vacía, el sistema DEBE (MUST) precargar exactamente 6
productos: 3 de categoría `BEBIDA` (Coca-Cola 1500.0, Agua mineral 1200.0,
Cerveza artesanal 2800.0) y 3 de categoría `COMIDA` (Milanesa con papas 8500.0,
Ravioles de ricota 7800.0, Ensalada César 6200.0). Si ya hay productos, no se
duplican.

#### Scenario: Primer arranque con base vacía

- **WHEN** el sistema arranca sin productos en la base
- **THEN** el catálogo queda con 6 productos: 3 bebidas y 3 comidas con los nombres y precios indicados

#### Scenario: Arranque posterior con catálogo existente

- **WHEN** el sistema arranca y ya hay productos en la base
- **THEN** el catálogo no se duplica ni se sobrescribe
