# Tasks

## 1. Dominio y persistencia

- [x] 1.1 Crear los enums `EstadoMesa`, `CategoriaProducto` y `EstadoComanda` en `domain/` y verificar con `./mvnw -q -B compile`
- [x] 1.2 Crear las entidades JPA `Mesa` y `Producto` (ids autogenerados, enums con `@Enumerated(STRING)`, `precio` como `BigDecimal`) y verificar que compila
- [x] 1.3 Crear las entidades `Comanda` y `ComandaItem` con la relación `@OneToMany` por composición (`cascade = ALL`, `orphanRemoval = true`) y verificar que compila
- [x] 1.4 Crear los repositorios Spring Data `MesaRepository`, `ProductoRepository`, `ComandaRepository` con los finders por mesa, estado y categoría, y verificar que el contexto Spring levanta con `./mvnw -q -B test`

## 2. Errores y configuración transversal

- [x] 2.1 Crear `RecursoNoEncontradoException` y `EstadoInvalidoException` en `service/` y verificar que compila
- [x] 2.2 Implementar `web/error/ApiExceptionHandler` (`@RestControllerAdvice`) que produzca `{ timestamp, status, error, message, path }` para 400 (validación, body ilegible, enum inválido), 404 y 409, y verificar la forma exacta con un test que provoque un 404 sobre `/api/mesas/999`
- [x] 2.3 Implementar `config/CorsConfig` permitiendo solo `http://localhost:4200` sobre `/api/**` y verificar con un test que la respuesta trae `Access-Control-Allow-Origin` para ese origen

## 3. Gestión de mesas

- [x] 3.1 Crear los DTOs `MesaResponse` y `OcuparMesaRequest` (`@NotNull`, `@Min(1)` en `comensales`) y el mapeo a `MesaResponse` incluyendo `comandaAbiertaId` derivado, y verificar que compila
- [x] 3.2 Implementar `MesaService` con listar, obtener, ocupar (409 si ya está `OCUPADA`, 400 si los comensales exceden la capacidad) y liberar (409 si está `LIBRE` o tiene comanda `ABIERTA`), y verificar que compila
- [x] 3.3 Implementar `MesaController` con `GET /api/mesas`, `GET /api/mesas/{id}`, `POST /api/mesas/{id}/ocupar` y `POST /api/mesas/{id}/liberar` devolviendo DTOs, y verificar con `curl` que `GET /api/mesas` responde las 6 mesas
- [x] 3.4 Escribir los tests de integración de mesas (listar, ocupar, ocupar una ya ocupada → 409, comensales > capacidad → 400, mesa inexistente → 404) y verificar que `./mvnw -q -B test` pasa

## 4. Catálogo de productos

- [x] 4.1 Crear `ProductoResponse` e implementar `ProductoService` con el listado y el filtro opcional por categoría, y verificar que compila
- [x] 4.2 Implementar `ProductoController` con `GET /api/productos` y `?categoria=`, devolviendo DTOs, y verificar con `curl` que responde 6 productos
- [x] 4.3 Escribir los tests de integración del catálogo (6 productos, 3 `BEBIDA` y 3 `COMIDA`, filtro por categoría, categoría inválida → 400) y verificar que `./mvnw -q -B test` pasa

## 5. Comandas

- [x] 5.1 Crear los DTOs `ComandaResponse`, `ComandaItemResponse`, `CrearComandaRequest` y `AgregarItemRequest` con sus validaciones (`@NotEmpty` en items, `@Min(1)` en cantidad, `@NotNull` en ids) y verificar que compila
- [x] 5.2 Implementar en `ComandaService` la creación de comanda (404 mesa/producto inexistente, 409 si la mesa ya tiene una `ABIERTA`, 400 items vacíos) con la rutina de acumulación de cantidad por producto, y verificar que compila
- [x] 5.3 Implementar en `ComandaService` agregar item (409 si la comanda está `CERRADA`), cerrar (409 si ya está `CERRADA`) y las consultas con filtros por `mesaId` y `estado`, y verificar que compila
- [x] 5.4 Implementar el cálculo del total en el servidor: subtotal = precio unitario × cantidad y total = suma de subtotales, recalculado en cada cambio e ignorando cualquier total enviado por el cliente; verificar con un test que una comanda de 2×1500 + 1×8500 da total 11500
- [x] 5.5 Implementar `ComandaController` con `GET /api/comandas`, `GET /api/comandas/{id}`, `POST /api/comandas` (201), `POST /api/comandas/{id}/items` y `POST /api/comandas/{id}/cerrar`, y verificar con `curl` el flujo ocupar → crear → agregar item → cerrar → liberar
- [x] 5.6 Escribir los tests de integración de comandas (crear, agregar item, acumular cantidad de un producto repetido, agregar a comanda cerrada → 409, segunda comanda sobre mesa con una abierta → 409, cerrar, liberar mesa con comanda abierta → 409, filtros del listado) y verificar que `./mvnw -q -B test` pasa

## 6. Datos iniciales

- [x] 6.1 Implementar `config/DataSeeder` que cargue las 6 mesas (capacidades 2, 2, 4, 4, 6, 6) y los 6 productos del contrato solo si el `count()` del repositorio correspondiente es 0, y verificar con un test que un segundo arranque no duplica filas
- [x] 6.2 Verificar con `curl` sobre una base recién creada que `GET /api/mesas` trae 6 mesas `LIBRE` y `GET /api/productos` trae los 6 productos con los nombres y precios exactos del contrato

## 7. Verificación integral

- [x] 7.1 Correr `./mvnw -q -B compile` y `./mvnw -q -B test` sin errores
- [x] 7.2 Levantar la app con `./mvnw spring-boot:run` y recorrer el flujo completo con `curl` (ocupar → crear comanda → agregar item → cerrar → liberar), comprobando status y cuerpos contra `API-CONTRACT.md`, y frenar el proceso al terminar
- [x] 7.3 Verificar que `restaurant.db` no aparece en `git status` y que el árbol de paquetes coincide con la estructura esperada de `AGENTS.md`
