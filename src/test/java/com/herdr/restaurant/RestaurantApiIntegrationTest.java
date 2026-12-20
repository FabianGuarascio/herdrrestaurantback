package com.herdr.restaurant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.herdr.restaurant.domain.EstadoComanda;
import com.herdr.restaurant.domain.Mesa;
import com.herdr.restaurant.repository.ComandaRepository;
import com.herdr.restaurant.repository.MesaRepository;
import com.herdr.restaurant.repository.ProductoRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tests de integracion contra el contrato de API-CONTRACT.md.
 * Usan una base SQLite propia en target/ para no pisar restaurant.db.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RestaurantApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MesaRepository mesaRepository;

    @Autowired
    private ComandaRepository comandaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * Deja el salon en su estado inicial: sin comandas, todas las mesas libres y
     * el stock del seed (la base de test persiste entre corridas).
     */
    @BeforeEach
    @Transactional
    void limpiarSalon() {
        comandaRepository.deleteAll();
        List<Mesa> mesas = mesaRepository.findAll();
        mesas.forEach(Mesa::liberar);
        mesaRepository.saveAll(mesas);
        StockApiIntegrationTest.restaurarStock(jdbcTemplate);
    }

    private Long idMesaConCapacidad(int capacidad) {
        return mesaRepository.findAllByOrderByNumeroAsc().stream()
                .filter(mesa -> mesa.getCapacidad() == capacidad)
                .findFirst()
                .orElseThrow()
                .getId();
    }

    private Long primerProductoId() {
        return productoRepository.findAllByOrderByIdAsc().get(0).getId();
    }

    // ------------------------------------------------------------------ mesas

    @Test
    @DisplayName("GET /api/mesas devuelve las 6 mesas del seed con la forma del contrato")
    void listarMesas() throws Exception {
        mockMvc.perform(get("/api/mesas"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$[0].numero").value(1))
                .andExpect(jsonPath("$[0].capacidad").value(2))
                .andExpect(jsonPath("$[0].estado").value("LIBRE"))
                .andExpect(jsonPath("$[0].comensales").value(0))
                .andExpect(jsonPath("$[0].comandaAbiertaId").doesNotExist())
                .andExpect(jsonPath("$[5].numero").value(6))
                .andExpect(jsonPath("$[5].capacidad").value(6));
    }

    @Test
    @DisplayName("GET /api/mesas/{id} inexistente devuelve 404 con la forma de error")
    void mesaInexistente() throws Exception {
        mockMvc.perform(get("/api/mesas/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value("/api/mesas/9999"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    @DisplayName("POST /api/mesas/{id}/ocupar ocupa una mesa libre")
    void ocuparMesa() throws Exception {
        Long mesaId = idMesaConCapacidad(4);

        mockMvc.perform(post("/api/mesas/" + mesaId + "/ocupar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comensales\": 4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(mesaId))
                .andExpect(jsonPath("$.estado").value("OCUPADA"))
                .andExpect(jsonPath("$.comensales").value(4));
    }

    @Test
    @DisplayName("Ocupar una mesa ya ocupada devuelve 409")
    void ocuparMesaYaOcupada() throws Exception {
        Long mesaId = idMesaConCapacidad(4);
        mockMvc.perform(post("/api/mesas/" + mesaId + "/ocupar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comensales\": 2}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/mesas/" + mesaId + "/ocupar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comensales\": 3}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.path").value("/api/mesas/" + mesaId + "/ocupar"));

        // El estado previo no se toca.
        mockMvc.perform(get("/api/mesas/" + mesaId))
                .andExpect(jsonPath("$.comensales").value(2));
    }

    @Test
    @DisplayName("Ocupar con comensales fuera de rango devuelve 400")
    void ocuparMesaComensalesInvalidos() throws Exception {
        Long mesaId = idMesaConCapacidad(2);

        mockMvc.perform(post("/api/mesas/" + mesaId + "/ocupar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comensales\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));

        mockMvc.perform(post("/api/mesas/" + mesaId + "/ocupar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comensales\": 5}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/mesas/" + mesaId))
                .andExpect(jsonPath("$.estado").value("LIBRE"));
    }

    @Test
    @DisplayName("Liberar una mesa ocupada sin comanda abierta la deja LIBRE")
    void liberarMesa() throws Exception {
        Long mesaId = idMesaConCapacidad(6);
        mockMvc.perform(post("/api/mesas/" + mesaId + "/ocupar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comensales\": 5}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/mesas/" + mesaId + "/liberar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("LIBRE"))
                .andExpect(jsonPath("$.comensales").value(0))
                .andExpect(jsonPath("$.comandaAbiertaId").doesNotExist());
    }

    // -------------------------------------------------------------- productos

    @Test
    @DisplayName("GET /api/productos devuelve 6 productos: 3 bebidas y 3 comidas")
    void listarProductos() throws Exception {
        MvcResult resultado = mockMvc.perform(get("/api/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$[0].nombre").value("Coca-Cola"))
                .andExpect(jsonPath("$[0].categoria").value("BEBIDA"))
                .andExpect(jsonPath("$[0].precio").value(1500.0))
                .andReturn();

        String json = resultado.getResponse().getContentAsString();
        assertThat(json).contains("Agua mineral", "Cerveza artesanal",
                "Milanesa con papas", "Ravioles de ricota");

        assertThat(productoRepository.findAllByOrderByIdAsc()).hasSize(6);
        mockMvc.perform(get("/api/productos").param("categoria", "BEBIDA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[*].categoria", org.hamcrest.Matchers.everyItem(
                        org.hamcrest.Matchers.is("BEBIDA"))));

        mockMvc.perform(get("/api/productos").param("categoria", "COMIDA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[*].categoria", org.hamcrest.Matchers.everyItem(
                        org.hamcrest.Matchers.is("COMIDA"))));
    }

    @Test
    @DisplayName("Filtrar productos por una categoria inexistente devuelve 400")
    void categoriaInvalida() throws Exception {
        mockMvc.perform(get("/api/productos").param("categoria", "POSTRE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // --------------------------------------------------------------- comandas

    @Test
    @DisplayName("Flujo completo: ocupar, crear comanda, agregar item, cerrar y liberar")
    void flujoCompleto() throws Exception {
        Long mesaId = idMesaConCapacidad(4);
        var productos = productoRepository.findAllByOrderByIdAsc();
        Long cocaId = productos.get(0).getId();      // Coca-Cola  1500.0
        Long milanesaId = productos.get(3).getId();  // Milanesa   8500.0

        mockMvc.perform(post("/api/mesas/" + mesaId + "/ocupar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comensales\": 3}"))
                .andExpect(status().isOk());

        // 2 x 1500 = 3000
        MvcResult creada = mockMvc.perform(post("/api/comandas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mesaId\": " + mesaId + ", \"items\": ["
                                + "{\"productoId\": " + cocaId + ", \"cantidad\": 2}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mesaId").value(mesaId))
                .andExpect(jsonPath("$.estado").value("ABIERTA"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].nombreProducto").value("Coca-Cola"))
                .andExpect(jsonPath("$.items[0].precioUnitario").value(1500.0))
                .andExpect(jsonPath("$.items[0].cantidad").value(2))
                .andExpect(jsonPath("$.items[0].subtotal").value(3000.0))
                .andExpect(jsonPath("$.total").value(3000.0))
                .andExpect(jsonPath("$.creadaEn").isNotEmpty())
                .andReturn();

        Long comandaId = extraerId(creada);

        // La mesa ahora expone la comanda abierta.
        mockMvc.perform(get("/api/mesas/" + mesaId))
                .andExpect(jsonPath("$.comandaAbiertaId").value(comandaId));

        // + 1 x 8500 => total 11500
        mockMvc.perform(post("/api/comandas/" + comandaId + "/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\": " + milanesaId + ", \"cantidad\": 1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.total").value(11500.0));

        // Liberar con comanda abierta -> 409
        mockMvc.perform(post("/api/mesas/" + mesaId + "/liberar"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"));

        mockMvc.perform(post("/api/comandas/" + comandaId + "/cerrar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CERRADA"))
                .andExpect(jsonPath("$.total").value(11500.0));

        mockMvc.perform(post("/api/mesas/" + mesaId + "/liberar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("LIBRE"))
                .andExpect(jsonPath("$.comensales").value(0));
    }

    @Test
    @DisplayName("Agregar un producto ya presente acumula la cantidad en el mismo item")
    void acumulaCantidadDelMismoProducto() throws Exception {
        Long mesaId = idMesaConCapacidad(4);
        Long productoId = primerProductoId();

        MvcResult creada = mockMvc.perform(post("/api/comandas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mesaId\": " + mesaId + ", \"items\": ["
                                + "{\"productoId\": " + productoId + ", \"cantidad\": 2}]}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long comandaId = extraerId(creada);

        mockMvc.perform(post("/api/comandas/" + comandaId + "/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\": " + productoId + ", \"cantidad\": 3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].cantidad").value(5))
                .andExpect(jsonPath("$.items[0].subtotal").value(7500.0))
                .andExpect(jsonPath("$.total").value(7500.0));
    }

    @Test
    @DisplayName("Una mesa no puede tener dos comandas abiertas")
    void segundaComandaAbiertaDevuelve409() throws Exception {
        Long mesaId = idMesaConCapacidad(6);
        Long productoId = primerProductoId();
        String body = "{\"mesaId\": " + mesaId + ", \"items\": ["
                + "{\"productoId\": " + productoId + ", \"cantidad\": 1}]}";

        mockMvc.perform(post("/api/comandas")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/comandas")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.path").value("/api/comandas"));
    }

    @Test
    @DisplayName("Agregar items a una comanda cerrada devuelve 409")
    void agregarItemAComandaCerrada() throws Exception {
        Long mesaId = idMesaConCapacidad(4);
        Long productoId = primerProductoId();

        MvcResult creada = mockMvc.perform(post("/api/comandas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mesaId\": " + mesaId + ", \"items\": ["
                                + "{\"productoId\": " + productoId + ", \"cantidad\": 1}]}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long comandaId = extraerId(creada);

        mockMvc.perform(post("/api/comandas/" + comandaId + "/cerrar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CERRADA"));

        mockMvc.perform(post("/api/comandas/" + comandaId + "/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\": " + productoId + ", \"cantidad\": 1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Cerrar dos veces tambien es conflicto.
        mockMvc.perform(post("/api/comandas/" + comandaId + "/cerrar"))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Crear una comanda sin items o con cantidad invalida devuelve 400")
    void comandaConItemsInvalidos() throws Exception {
        Long mesaId = idMesaConCapacidad(4);
        Long productoId = primerProductoId();

        mockMvc.perform(post("/api/comandas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mesaId\": " + mesaId + ", \"items\": []}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/comandas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mesaId\": " + mesaId + ", \"items\": ["
                                + "{\"productoId\": " + productoId + ", \"cantidad\": 0}]}"))
                .andExpect(status().isBadRequest());

        assertThat(comandaRepository.count()).isZero();
    }

    @Test
    @DisplayName("Crear una comanda con mesa o producto inexistente devuelve 404")
    void comandaConReferenciasInexistentes() throws Exception {
        Long mesaId = idMesaConCapacidad(4);

        mockMvc.perform(post("/api/comandas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mesaId\": 9999, \"items\": ["
                                + "{\"productoId\": 1, \"cantidad\": 1}]}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/comandas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mesaId\": " + mesaId + ", \"items\": ["
                                + "{\"productoId\": 9999, \"cantidad\": 1}]}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/comandas/9999"))
                .andExpect(status().isNotFound());

        assertThat(comandaRepository.count()).isZero();
    }

    @Test
    @DisplayName("GET /api/comandas filtra por mesaId y estado")
    void listarComandasConFiltros() throws Exception {
        Long mesaA = idMesaConCapacidad(2);
        Long mesaB = idMesaConCapacidad(6);
        Long productoId = primerProductoId();

        MvcResult comandaA = mockMvc.perform(post("/api/comandas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mesaId\": " + mesaA + ", \"items\": ["
                                + "{\"productoId\": " + productoId + ", \"cantidad\": 1}]}"))
                .andExpect(status().isCreated())
                .andReturn();

        mockMvc.perform(post("/api/comandas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mesaId\": " + mesaB + ", \"items\": ["
                                + "{\"productoId\": " + productoId + ", \"cantidad\": 1}]}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/comandas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/comandas").param("mesaId", String.valueOf(mesaA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].mesaId").value(mesaA));

        mockMvc.perform(post("/api/comandas/" + extraerId(comandaA) + "/cerrar"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/comandas").param("estado", "ABIERTA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].mesaId").value(mesaB));

        mockMvc.perform(get("/api/comandas")
                        .param("mesaId", String.valueOf(mesaA))
                        .param("estado", "CERRADA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        assertThat(comandaRepository.findByEstadoOrderByIdAsc(EstadoComanda.ABIERTA)).hasSize(1);
    }

    // ------------------------------------------------------------------- cors

    @Test
    @DisplayName("CORS permite el origen del frontend Angular")
    void corsPermiteElFrontend() throws Exception {
        mockMvc.perform(options("/api/mesas")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin",
                        "http://localhost:4200"));
    }

    private Long extraerId(MvcResult resultado) throws Exception {
        String json = resultado.getResponse().getContentAsString();
        return Long.valueOf(com.jayway.jsonpath.JsonPath.read(json, "$.id").toString());
    }
}
