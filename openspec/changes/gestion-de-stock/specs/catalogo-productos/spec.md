# Spec Delta

## MODIFIED Requirements

### Requirement: Catálogo de productos consultable

El sistema DEBE (MUST) exponer el listado de productos disponibles. Cada producto expone
su identificador, nombre, categoría (`BEBIDA` o `COMIDA`), precio como número
decimal y stock como entero mayor o igual a 0. Los productos con stock 0 se siguen
listando: no se ocultan del catálogo.

#### Scenario: Listar el catálogo completo

- **WHEN** un cliente pide el listado de productos
- **THEN** el sistema responde `200` con todos los productos
- **AND** cada producto incluye `id`, `nombre`, `categoria`, `precio` y `stock`

#### Scenario: El precio viaja como número

- **WHEN** un cliente lee un producto del catálogo
- **THEN** `precio` es un número decimal y no una cadena de texto

#### Scenario: Un producto sin stock sigue en el catálogo

- **WHEN** un producto tiene `stock` 0 y un cliente pide el listado de productos
- **THEN** el producto aparece en la respuesta con `stock` 0

### Requirement: Catálogo precargado al arrancar

Cuando la base de datos está vacía, el sistema DEBE (MUST) precargar exactamente 6
productos: 3 de categoría `BEBIDA` (Coca-Cola 1500.0, Agua mineral 1200.0,
Cerveza artesanal 2800.0) y 3 de categoría `COMIDA` (Milanesa con papas 8500.0,
Ravioles de ricota 7800.0, Ensalada César 6200.0), con stock inicial 24, 24, 12,
10, 8 y 6 respectivamente. Si ya hay productos, no se duplican ni se pisa su stock.

#### Scenario: Primer arranque con base vacía

- **WHEN** el sistema arranca sin productos en la base
- **THEN** el catálogo queda con 6 productos: 3 bebidas y 3 comidas con los nombres y precios indicados
- **AND** el stock de cada uno es el stock inicial indicado

#### Scenario: Arranque posterior con catálogo existente

- **WHEN** el sistema arranca y ya hay productos en la base
- **THEN** el catálogo no se duplica ni se sobrescribe
- **AND** el stock de cada producto conserva el valor que tenía antes del arranque
