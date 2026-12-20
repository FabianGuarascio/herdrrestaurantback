package com.herdr.restaurant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.herdr.restaurant.config.DataSeeder;
import com.herdr.restaurant.domain.Mesa;
import com.herdr.restaurant.domain.Producto;
import com.herdr.restaurant.repository.ComandaRepository;
import com.herdr.restaurant.repository.MesaRepository;
import com.herdr.restaurant.repository.MovimientoStockRepository;
import com.herdr.restaurant.repository.ProductoRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Tests de integracion de la seccion "v2 — Stock" de API-CONTRACT.md.
 * Comparten la base de test con RestaurantApiIntegrationTest.
 */
@SpringBootTest
@AutoConfigureMockMvc
class StockApiIntegrationTest {

    private static final String COCA = "Coca-Cola";
    private static final String MILANESA = "Milanesa con papas";
    private static final String ENSALADA = "Ensalada C\u00e9sar";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MesaRepository mesaRepository;

    @Autowired
    private ComandaRepository comandaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private MovimientoStockRepository movimientoRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSeeder dataSeeder;

    /** Restaura el stock inicial del contrato y borra el historial de movimientos. */
    static void restaurarStock(JdbcTemplate jdbc) {
        jdbc.update("delete from movimiento_stock");
        DataSeeder.STOCK_INICIAL.forEach((nombre, stock) ->
                jdbc.update("update producto set stock = ? where nombre = ?", stock, nombre));
    }

    @BeforeEach
    void limpiar() {
        comandaRepository.deleteAll();
        List<Mesa> mesas = mesaRepository.findAll();
        mesas.forEach(Mesa::liberar);
        mesaRepository.saveAll(mesas);
        restaurarStock(jdbcTemplate);
    }

    // ---------------------------------------------------------------- helpers

    private Producto producto(String nombre) {
        return productoRepository.findAllByOrderByIdAsc().stream()
                .filter(p -> p.getNombre().equals(nombre))
                .findFirst()
                .orElseThrow();
    }

    private Long id(String nombre) {
        return producto(nombre).getId();
    }

    private int stock(String nombre) {
        return producto(nombre).getStock();
    }

    private void fijarStock(String nombre, int stock) {
        jdbcTemplate.update("update producto set stock = ? where nombre = ?", stock, nombre);
    }

    private Long mesaConCapacidad(int capacidad) {
        return mesaRepository.findAllByOrderByNumeroAsc().stream()
                .filter(mesa -> mesa.getCapacidad() == capacidad)
                .findFirst()
                .orElseThrow()
                .getId();
    }

    private static String item(Long productoId, int cantidad) {
        return "{\"productoId\": " + productoId + ", \"cantidad\": " + cantidad + "}";
    }

    private ResultActions crearComanda(Long mesaId, String... items) throws Exception {
        return mockMvc.perform(post("/api/comandas")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"mesaId\": " + mesaId + ", \"items\": ["
                        + String.join(", ", items) + "]}"));
    }

    private ResultActions agregarItem(Long comandaId, Long productoId, int cantidad)
            throws Exception {
        return mockMvc.perform(post("/api/comandas/" + comandaId + "/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(item(productoId, cantidad)));
    }

    private ResultActions ingreso(Long productoId, String body) throws Exception {
        return mockMvc.perform(post("/api/stock/" + productoId + "/ingreso")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private Long extraerId(MvcResult resultado) throws Exception {
        String json = resultado.getResponse().getContentAsString();
        return Long.valueOf(com.jayway.jsonpath.JsonPath.read(json, "$.id").toString());
    }

    // ----------------------------------------------------- catalogo con stock

    @Test
    @DisplayName("GET /api/productos y GET /api/stock exponen el stock inicial del seed")
    void productosExponenStock() throws Exception {
        mockMvc.perform(get("/api/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value(COCA))
                .andExpect(jsonPath("$[0].stock").value(24))
                .andExpect(jsonPath("$[1].stock").value(24))
                .andExpect(jsonPath("$[2].stock").value(12))
                .andExpect(jsonPath("$[3].stock").value(10))
                .andExpect(jsonPath("$[4].stock").value(8))
                .andExpect(jsonPath("$[5].stock").value(6));

        mockMvc.perform(get("/api/stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].categoria").value("BEBIDA"))
                .andExpect(jsonPath("$[0].precio").value(1500.0))
                .andExpect(jsonPath("$[0].stock").value(24));
    }

    @Test
    @DisplayName("GET /api/stock/{id} devuelve el producto y 404 si no existe")
    void obtenerStock() throws Exception {
        mockMvc.perform(get("/api/stock/" + id(MILANESA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value(MILANESA))
                .andExpect(jsonPath("$.stock").value(10));

        mockMvc.perform(get("/api/stock/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/api/stock/9999"));
    }

    // ---------------------------------------------------------------- ingreso

    @Test
    @DisplayName("POST /api/stock/{id}/ingreso suma stock y registra un INGRESO")
    void ingresoDeStock() throws Exception {
        Long cocaId = id(COCA);

        ingreso(cocaId, "{\"cantidad\": 12}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(cocaId))
                .andExpect(jsonPath("$.nombre").value(COCA))
                .andExpect(jsonPath("$.stock").value(36));

        assertThat(stock(COCA)).isEqualTo(36);

        mockMvc.perform(get("/api/stock/" + cocaId + "/movimientos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].productoId").value(cocaId))
                .andExpect(jsonPath("$[0].nombreProducto").value(COCA))
                .andExpect(jsonPath("$[0].tipo").value("INGRESO"))
                .andExpect(jsonPath("$[0].cantidad").value(12))
                .andExpect(jsonPath("$[0].stockResultante").value(36))
                .andExpect(jsonPath("$[0].fecha").value(
                        org.hamcrest.Matchers.matchesPattern(
                                "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z")));
    }

    @Test
    @DisplayName("Ingreso con cantidad invalida devuelve 400 y no cambia el stock")
    void ingresoInvalido() throws Exception {
        Long cocaId = id(COCA);

        for (String body : List.of("{\"cantidad\": 0}", "{\"cantidad\": -3}", "{}",
                "{\"cantidad\": 1.5}", "{\"cantidad\": \"muchas\"}")) {
            ingreso(cocaId, body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.path").value("/api/stock/" + cocaId + "/ingreso"));
        }

        assertThat(stock(COCA)).isEqualTo(24);
        assertThat(movimientoRepository.count()).isZero();
    }

    @Test
    @DisplayName("Ingreso y movimientos de un producto inexistente devuelven 404")
    void stockDeProductoInexistente() throws Exception {
        ingreso(9999L, "{\"cantidad\": 5}").andExpect(status().isNotFound());
        mockMvc.perform(get("/api/stock/9999/movimientos")).andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------- filtros

    @Test
    @DisplayName("GET /api/stock filtra por categoria, soloSinStock y ambos combinados")
    void filtrosDelListado() throws Exception {
        mockMvc.perform(get("/api/stock").param("categoria", "BEBIDA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[*].categoria", everyItem(is("BEBIDA"))));

        mockMvc.perform(get("/api/stock").param("soloSinStock", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Se agota la ensalada pidiendo exactamente su stock.
        crearComanda(mesaConCapacidad(4), item(id(ENSALADA), 6))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/stock").param("soloSinStock", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nombre").value(ENSALADA))
                .andExpect(jsonPath("$[0].stock").value(0));

        mockMvc.perform(get("/api/stock").param("soloSinStock", "false"))
                .andExpect(jsonPath("$.length()").value(6));

        mockMvc.perform(get("/api/stock")
                        .param("categoria", "COMIDA").param("soloSinStock", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nombre").value(ENSALADA));

        mockMvc.perform(get("/api/stock")
                        .param("categoria", "BEBIDA").param("soloSinStock", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/stock").param("categoria", "POSTRE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Un producto sin stock NO se oculta del catalogo.
        mockMvc.perform(get("/api/productos"))
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$[5].nombre").value(ENSALADA))
                .andExpect(jsonPath("$[5].stock").value(0));
    }

    // ------------------------------------------------- descuento en comandas

    @Test
    @DisplayName("Crear una comanda descuenta stock y registra un CONSUMO")
    void crearComandaDescuentaStock() throws Exception {
        Long cocaId = id(COCA);

        crearComanda(mesaConCapacidad(4), item(cocaId, 2))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(3000.0));

        assertThat(stock(COCA)).isEqualTo(22);
        mockMvc.perform(get("/api/stock/" + cocaId + "/movimientos"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].tipo").value("CONSUMO"))
                .andExpect(jsonPath("$[0].cantidad").value(2))
                .andExpect(jsonPath("$[0].stockResultante").value(22));
    }

    @Test
    @DisplayName("Agregar un item a una comanda abierta descuenta stock")
    void agregarItemDescuentaStock() throws Exception {
        MvcResult creada = crearComanda(mesaConCapacidad(4), item(id(COCA), 1))
                .andExpect(status().isCreated())
                .andReturn();

        agregarItem(extraerId(creada), id(MILANESA), 3)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1500.0 + 3 * 8500.0));

        assertThat(stock(MILANESA)).isEqualTo(7);
        assertThat(stock(COCA)).isEqualTo(23);
        mockMvc.perform(get("/api/stock/" + id(MILANESA) + "/movimientos"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].tipo").value("CONSUMO"))
                .andExpect(jsonPath("$[0].stockResultante").value(7));
    }

    @Test
    @DisplayName("Un producto repetido en el pedido inicial descuenta la suma en un solo CONSUMO")
    void productoRepetidoDescuentaLaSuma() throws Exception {
        Long cocaId = id(COCA);

        crearComanda(mesaConCapacidad(4), item(cocaId, 2), item(cocaId, 3))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].cantidad").value(5));

        assertThat(stock(COCA)).isEqualTo(19);
        mockMvc.perform(get("/api/stock/" + cocaId + "/movimientos"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].cantidad").value(5))
                .andExpect(jsonPath("$[0].stockResultante").value(19));
    }

    @Test
    @DisplayName("Pedir exactamente el stock disponible se acepta y deja el stock en 0")
    void pedirExactamenteElStock() throws Exception {
        MvcResult creada = crearComanda(mesaConCapacidad(4), item(id(COCA), 1))
                .andExpect(status().isCreated())
                .andReturn();

        agregarItem(extraerId(creada), id(ENSALADA), 6).andExpect(status().isOk());

        assertThat(stock(ENSALADA)).isZero();
    }

    // --------------------------------------------------- 409 y atomicidad

    @Test
    @DisplayName("Stock insuficiente devuelve 409 con el mensaje exacto del contrato")
    void mensajeExactoDeStockInsuficiente() throws Exception {
        fijarStock(COCA, 2);

        crearComanda(mesaConCapacidad(4), item(id(COCA), 5))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message")
                        .value("Stock insuficiente de Coca-Cola: quedan 2, pediste 5"))
                .andExpect(jsonPath("$.path").value("/api/comandas"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    @DisplayName("ATOMICO: tras el 409 al crear no hay comanda ni descuento ni movimientos")
    void crearComandaConStockInsuficienteNoAplicaNada() throws Exception {
        Long mesaId = mesaConCapacidad(4);

        // El primer item alcanza y el segundo no: no se debe descontar ni el primero.
        crearComanda(mesaId, item(id(COCA), 3), item(id(MILANESA), 1), item(id(ENSALADA), 7))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Stock insuficiente de Ensalada C\u00e9sar: quedan 6, pediste 7"));

        assertThat(comandaRepository.count()).isZero();
        assertThat(movimientoRepository.count()).isZero();
        assertThat(stock(COCA)).isEqualTo(24);
        assertThat(stock(MILANESA)).isEqualTo(10);
        assertThat(stock(ENSALADA)).isEqualTo(6);

        mockMvc.perform(get("/api/mesas/" + mesaId))
                .andExpect(jsonPath("$.comandaAbiertaId").doesNotExist());
        mockMvc.perform(get("/api/comandas"))
                .andExpect(jsonPath("$.length()").value(0));

        // La mesa sigue pudiendo abrir una comanda valida.
        crearComanda(mesaId, item(id(COCA), 3)).andExpect(status().isCreated());
        assertThat(stock(COCA)).isEqualTo(21);
    }

    @Test
    @DisplayName("ATOMICO: tras el 409 al agregar item la comanda y el stock no cambian")
    void agregarItemConStockInsuficienteNoAplicaNada() throws Exception {
        MvcResult creada = crearComanda(mesaConCapacidad(4), item(id(COCA), 1))
                .andExpect(status().isCreated())
                .andReturn();
        Long comandaId = extraerId(creada);

        agregarItem(comandaId, id(ENSALADA), 10)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Stock insuficiente de Ensalada C\u00e9sar: quedan 6, pediste 10"));

        mockMvc.perform(get("/api/comandas/" + comandaId))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.total").value(1500.0));
        assertThat(stock(ENSALADA)).isEqualTo(6);
        assertThat(stock(COCA)).isEqualTo(23);
        assertThat(movimientoRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("Un producto repetido cuya suma supera el stock se rechaza por la suma")
    void productoRepetidoCuyaSumaSuperaElStock() throws Exception {
        fijarStock(ENSALADA, 5);

        crearComanda(mesaConCapacidad(4), item(id(ENSALADA), 3), item(id(ENSALADA), 3))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Stock insuficiente de Ensalada C\u00e9sar: quedan 5, pediste 6"));

        assertThat(comandaRepository.count()).isZero();
        assertThat(stock(ENSALADA)).isEqualTo(5);
    }

    // ------------------------------------------- cerrar / liberar no tocan stock

    @Test
    @DisplayName("Cerrar la comanda y liberar la mesa no tocan el stock")
    void cerrarYLiberarNoTocanElStock() throws Exception {
        Long mesaId = mesaConCapacidad(4);
        mockMvc.perform(post("/api/mesas/" + mesaId + "/ocupar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comensales\": 2}"))
                .andExpect(status().isOk());

        MvcResult creada = crearComanda(mesaId, item(id(COCA), 2))
                .andExpect(status().isCreated())
                .andReturn();
        assertThat(stock(COCA)).isEqualTo(22);

        mockMvc.perform(post("/api/comandas/" + extraerId(creada) + "/cerrar"))
                .andExpect(status().isOk());
        assertThat(stock(COCA)).isEqualTo(22);

        mockMvc.perform(post("/api/mesas/" + mesaId + "/liberar"))
                .andExpect(status().isOk());
        assertThat(stock(COCA)).isEqualTo(22);
        assertThat(movimientoRepository.count()).isEqualTo(1);
    }

    // ------------------------------------------------------------ movimientos

    @Test
    @DisplayName("Movimientos: mas recientes primero y lista vacia si no hubo cambios")
    void movimientosOrdenados() throws Exception {
        Long cocaId = id(COCA);

        ingreso(cocaId, "{\"cantidad\": 6}").andExpect(status().isOk());
        crearComanda(mesaConCapacidad(4), item(cocaId, 4)).andExpect(status().isCreated());

        mockMvc.perform(get("/api/stock/" + cocaId + "/movimientos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].tipo").value("CONSUMO"))
                .andExpect(jsonPath("$[0].cantidad").value(4))
                .andExpect(jsonPath("$[0].stockResultante").value(26))
                .andExpect(jsonPath("$[1].tipo").value("INGRESO"))
                .andExpect(jsonPath("$[1].cantidad").value(6))
                .andExpect(jsonPath("$[1].stockResultante").value(30));

        mockMvc.perform(get("/api/stock/" + id(MILANESA) + "/movimientos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ------------------------------------------------------------------- seed

    @Test
    @DisplayName("El seeder no pisa un stock existente y completa el de productos v1 sin stock")
    void seederNoPisaElStock() throws Exception {
        fijarStock(COCA, 3);
        fijarStock(MILANESA, 0);
        // Producto de una base v1: la columna stock recien agregada queda en null.
        jdbcTemplate.update("update producto set stock = null where nombre = ?", ENSALADA);

        dataSeeder.run(new DefaultApplicationArguments());

        assertThat(productoRepository.count()).isEqualTo(6);
        assertThat(stock(COCA)).isEqualTo(3);
        assertThat(stock(MILANESA)).isZero();
        assertThat(stock(ENSALADA)).isEqualTo(6);
    }
}
