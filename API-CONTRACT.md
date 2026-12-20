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
