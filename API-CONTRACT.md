# Contrato de API — Restaurante

> **Fuente de verdad compartida entre `front` y `back`.**
> Ningún agente cambia este archivo por su cuenta. Si algo no cierra, se frena y se pregunta.
> Copia idéntica en ambos repos.

- **Base URL backend:** `http://localhost:8080`
- **Origen del front (CORS permitido):** `http://localhost:4200`
- **Formato:** JSON, `Content-Type: application/json`
- **Nombres de campos:** `camelCase`
- **Montos:** número decimal en pesos (ej. `1500.50`), nunca string
- **Fechas:** ISO-8601 UTC (ej. `2026-12-19T21:30:00Z`)

---

## Modelos

### Mesa
```json
{
  "id": 1,
  "numero": 1,
  "capacidad": 4,
  "estado": "LIBRE",
  "comensales": 0,
  "comandaAbiertaId": null
}
```
- `estado`: `"LIBRE"` | `"OCUPADA"`
- `comensales`: 0 si está libre
- `comandaAbiertaId`: id de la comanda abierta, o `null`

### Producto
```json
{ "id": 1, "nombre": "Coca-Cola", "categoria": "BEBIDA", "precio": 1500.0 }
```
- `categoria`: `"BEBIDA"` | `"COMIDA"`

### ComandaItem
```json
{
  "id": 10,
  "productoId": 1,
  "nombreProducto": "Coca-Cola",
  "precioUnitario": 1500.0,
  "cantidad": 2,
  "subtotal": 3000.0
}
```

### Comanda
```json
{
  "id": 5,
  "mesaId": 1,
  "estado": "ABIERTA",
  "items": [ /* ComandaItem[] */ ],
  "total": 3000.0,
  "creadaEn": "2026-12-19T21:30:00Z"
}
```
- `estado`: `"ABIERTA"` | `"CERRADA"`
- `total`: calculado por el backend. El front **nunca** lo manda ni lo recalcula.

---

## Endpoints

### Mesas

| Método | Ruta | Body | Respuesta |
|---|---|---|---|
| `GET` | `/api/mesas` | — | `200` `Mesa[]` |
| `GET` | `/api/mesas/{id}` | — | `200` `Mesa` · `404` |
| `POST` | `/api/mesas/{id}/ocupar` | `{ "comensales": 4 }` | `200` `Mesa` · `400` · `404` · `409` |
| `POST` | `/api/mesas/{id}/liberar` | — | `200` `Mesa` · `404` · `409` |

- `ocupar`: `409` si la mesa ya está `OCUPADA`. `400` si `comensales` < 1 o > `capacidad`.
- `liberar`: `409` si tiene una comanda `ABIERTA`. Hay que cerrarla primero.

### Productos

| Método | Ruta | Body | Respuesta |
|---|---|---|---|
| `GET` | `/api/productos` | — | `200` `Producto[]` |

- Opcional: `?categoria=BEBIDA` para filtrar.

### Comandas

| Método | Ruta | Body | Respuesta |
|---|---|---|---|
| `GET` | `/api/comandas` | — | `200` `Comanda[]` |
| `GET` | `/api/comandas/{id}` | — | `200` `Comanda` · `404` |
| `POST` | `/api/comandas` | `{ "mesaId": 1, "items": [{ "productoId": 1, "cantidad": 2 }] }` | `201` `Comanda` · `400` · `404` · `409` |
| `POST` | `/api/comandas/{id}/items` | `{ "productoId": 3, "cantidad": 1 }` | `200` `Comanda` · `404` · `409` |
| `POST` | `/api/comandas/{id}/cerrar` | — | `200` `Comanda` · `404` · `409` |

- `GET /api/comandas` acepta `?mesaId=1` y `?estado=ABIERTA`.
- `POST /api/comandas`: `409` si la mesa ya tiene una comanda `ABIERTA`. `400` si `items` está vacío o alguna `cantidad` < 1.
- Agregar items a una comanda `CERRADA` → `409`.
- Si el producto ya está en la comanda, se **suma la cantidad** al item existente (no se duplica la fila).

---

## Errores

Todos los errores usan la misma forma:

```json
{
  "timestamp": "2026-12-19T21:30:00Z",
  "status": 409,
  "error": "Conflict",
  "message": "La mesa 1 ya tiene una comanda abierta",
  "path": "/api/comandas"
}
```

| Código | Cuándo |
|---|---|
| `400` | Validación de entrada (cantidad inválida, comensales fuera de rango) |
| `404` | El recurso no existe |
| `409` | Estado inválido para la operación (mesa ocupada, comanda cerrada) |

---

## Datos iniciales (seed)

El backend carga esto al arrancar si la base está vacía.

**Mesas:** 6 mesas, todas `LIBRE`.

| numero | capacidad |
|---|---|
| 1 | 2 |
| 2 | 2 |
| 3 | 4 |
| 4 | 4 |
| 5 | 6 |
| 6 | 6 |

**Productos:** exactamente 3 bebidas y 3 comidas.

| nombre | categoria | precio |
|---|---|---|
| Coca-Cola | BEBIDA | 1500.0 |
| Agua mineral | BEBIDA | 1200.0 |
| Cerveza artesanal | BEBIDA | 2800.0 |
| Milanesa con papas | COMIDA | 8500.0 |
| Ravioles de ricota | COMIDA | 7800.0 |
| Ensalada César | COMIDA | 6200.0 |

---

# v2 — Stock

> Ampliación del contrato. Todo lo de arriba sigue vigente sin cambios salvo lo que se
> indique explícitamente acá.

## Cambio en `Producto` (BREAKING)

`Producto` ahora incluye `stock`:

```json
{ "id": 1, "nombre": "Coca-Cola", "categoria": "BEBIDA", "precio": 1500.0, "stock": 24 }
```

- `stock`: entero >= 0. Unidades disponibles.
- Un producto con `stock: 0` sigue apareciendo en `GET /api/productos`. **No se oculta**:
  el front lo muestra deshabilitado. Ocultarlo confundiría al mozo que lo busca.

## Modelo `MovimientoStock`

```json
{
  "id": 7,
  "productoId": 1,
  "nombreProducto": "Coca-Cola",
  "tipo": "INGRESO",
  "cantidad": 12,
  "stockResultante": 24,
  "fecha": "2026-12-20T01:15:00Z"
}
```

- `tipo`: `"INGRESO"` (reposición manual) | `"CONSUMO"` (descontado por una comanda)
- `cantidad`: siempre positivo. El signo lo da `tipo`.
- `stockResultante`: el stock que quedó **después** del movimiento.

## Endpoints de stock

| Método | Ruta | Body | Respuesta |
|---|---|---|---|
| `GET` | `/api/stock` | — | `200` `Producto[]` (con `stock`) |
| `GET` | `/api/stock/{productoId}` | — | `200` `Producto` · `404` |
| `POST` | `/api/stock/{productoId}/ingreso` | `{ "cantidad": 12 }` | `200` `Producto` · `400` · `404` |
| `GET` | `/api/stock/{productoId}/movimientos` | — | `200` `MovimientoStock[]` · `404` |

- `GET /api/stock` acepta `?categoria=BEBIDA` y `?soloSinStock=true`.
- `ingreso`: `cantidad` debe ser entero >= 1, si no `400`.
- `movimientos`: más recientes primero.

## Descuento de stock

**El stock se descuenta en el momento en que el producto entra a la comanda**, no al cerrarla.

Aplica a los dos endpoints que agregan items:

- `POST /api/comandas` (con sus items iniciales)
- `POST /api/comandas/{id}/items`

Reglas:

1. Si la cantidad pedida supera el stock disponible → **`409`**, y **no se aplica nada**
   de la operación (ni la comanda ni ningún item). Es todo o nada.
2. Mensaje del `409`, exacto:
   `"Stock insuficiente de Coca-Cola: quedan 2, pediste 5"`
3. Cada descuento genera un `MovimientoStock` de tipo `CONSUMO`.
4. **Cerrar una comanda NO toca el stock** — ya se descontó al agregar.
5. **Liberar una mesa NO devuelve stock.**
6. No hay operación de cancelar/devolver en esta versión.

## Datos iniciales (seed) — stock

Se agrega al seed existente. Si la base ya tiene productos, **no se pisa el stock**.

| producto | stock inicial |
|---|---|
| Coca-Cola | 24 |
| Agua mineral | 24 |
| Cerveza artesanal | 12 |
| Milanesa con papas | 10 |
| Ravioles de ricota | 8 |
| Ensalada César | 6 |

## Alcance del frontend

- **Pantalla de stock** en su propia ruta: lista de productos con su stock, separados por
  categoría, destacando los que están en 0 y los que están bajos (`stock <= 3`).
- **Reponer stock** desde esa pantalla: cantidad + confirmar, contra `POST .../ingreso`.
- **En la carga de comandas**: un producto con `stock: 0` se muestra **deshabilitado**,
  con el motivo visible en texto (no solo color ni solo el atributo `disabled`).
- No permitir pedir una cantidad mayor al stock disponible: validar antes de salir al
  backend, y además mostrar el `message` del `409` si el backend igual lo rechaza
  (puede pasar: otro mozo consumió el stock mientras tanto).
