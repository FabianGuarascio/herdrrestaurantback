# Proposal

## Why

El salón del restaurante se maneja hoy en papel: no hay forma de saber desde un
sistema qué mesas están libres, cuánta gente hay sentada ni qué pidió cada mesa.
El frontend Angular ya tiene un contrato de API acordado (`API-CONTRACT.md`) y
necesita un backend que lo implemente para poder mostrar el estado del salón y
tomar comandas.

## What Changes

- Se introduce la API REST del salón sobre Spring Boot 4.2.1 + Spring Data JPA con
  persistencia local en SQLite (`restaurant.db`), sin dependencias de nube.
- **Mesas**: listado y detalle, ocupar una mesa con una cantidad de comensales y
  liberarla. Se validan las transiciones de estado (`LIBRE` ⇄ `OCUPADA`) y la
  capacidad de la mesa.
- **Productos**: catálogo de solo lectura con filtro opcional por categoría
  (`BEBIDA` / `COMIDA`). Alta/baja/edición de productos queda fuera de alcance.
- **Comandas**: crear una comanda sobre una mesa ocupada, agregar items, cerrarla y
  consultarlas filtrando por mesa y estado. El **total lo calcula siempre el
  backend**; el cliente nunca lo envía. Agregar un producto que ya figura en la
  comanda **acumula cantidad** sobre el item existente en vez de duplicar la fila.
- **Errores uniformes**: todas las respuestas de error usan la forma
  `{ timestamp, status, error, message, path }` definida en el contrato; `400`
  validación de entrada, `404` recurso inexistente, `409` estado inválido.
- **Datos iniciales**: un seeder carga 6 mesas y 6 productos (3 bebidas y 3 comidas)
  solo si la base está vacía, para que el front tenga con qué trabajar.
- **CORS**: se habilita únicamente el origen `http://localhost:4200`.
- Sin cambios que rompan nada: es la primera versión del backend.

## Capabilities

### New Capabilities

- `gestion-mesas`: estado del salón — inventario de mesas, su estado de ocupación,
  la cantidad de comensales sentados y las reglas de ocupar/liberar.
- `catalogo-productos`: los productos que se pueden pedir, su categoría y su precio
  vigente, expuestos para que el salón arme pedidos.
- `comandas`: el pedido de una mesa — creación, items, acumulación de cantidades,
  cálculo del total y ciclo de vida abierta/cerrada.

### Modified Capabilities

_Ninguna: el proyecto todavía no tiene specs publicadas._

## Impact

- **Código nuevo** bajo `com.herdr.restaurant`: `domain/` (entidades JPA y enums),
  `repository/`, `service/`, `web/` + `web/dto/`, `web/error/`, `config/`
  (`CorsConfig`, `DataSeeder`).
- **API pública**: aparecen `/api/mesas`, `/api/productos` y `/api/comandas`. El
  frontend depende de estas rutas y nombres de campos tal como los fija
  `API-CONTRACT.md`.
- **Persistencia**: se crea el esquema vía `spring.jpa.hibernate.ddl-auto=update`
  sobre SQLite. No hay migraciones; `restaurant.db` queda ignorado por git y se
  regenera solo.
- **Dependencias**: ya presentes en el `pom.xml` (web-mvc, data-jpa, validation,
  `sqlite-jdbc`, `hibernate-community-dialects`). No se agregan nuevas.
- **Tests**: se suma una suite de integración `@SpringBootTest` + `MockMvc`.
