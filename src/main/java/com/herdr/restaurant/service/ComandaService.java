package com.herdr.restaurant.service;

import com.herdr.restaurant.domain.Comanda;
import com.herdr.restaurant.domain.EstadoComanda;
import com.herdr.restaurant.domain.Mesa;
import com.herdr.restaurant.domain.Producto;
import com.herdr.restaurant.repository.ComandaRepository;
import com.herdr.restaurant.repository.MesaRepository;
import com.herdr.restaurant.repository.ProductoRepository;
import com.herdr.restaurant.web.dto.ComandaResponse;
import com.herdr.restaurant.web.dto.CrearComandaRequest;
import com.herdr.restaurant.web.dto.DtoMapper;
import com.herdr.restaurant.web.dto.ItemRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ComandaService {

    private final ComandaRepository comandaRepository;
    private final MesaRepository mesaRepository;
    private final ProductoRepository productoRepository;
    private final StockService stockService;

    public ComandaService(ComandaRepository comandaRepository,
            MesaRepository mesaRepository,
            ProductoRepository productoRepository,
            StockService stockService) {
        this.comandaRepository = comandaRepository;
        this.mesaRepository = mesaRepository;
        this.productoRepository = productoRepository;
        this.stockService = stockService;
    }

    @Transactional(readOnly = true)
    public List<ComandaResponse> listar(Long mesaId, EstadoComanda estado) {
        List<Comanda> comandas;
        if (mesaId != null && estado != null) {
            comandas = comandaRepository.findByMesaIdAndEstadoOrderByIdAsc(mesaId, estado);
        } else if (mesaId != null) {
            comandas = comandaRepository.findByMesaIdOrderByIdAsc(mesaId);
        } else if (estado != null) {
            comandas = comandaRepository.findByEstadoOrderByIdAsc(estado);
        } else {
            comandas = comandaRepository.findAllByOrderByIdAsc();
        }
        return comandas.stream().map(DtoMapper::toComandaResponse).toList();
    }

    @Transactional(readOnly = true)
    public ComandaResponse obtener(Long id) {
        return DtoMapper.toComandaResponse(buscarComanda(id));
    }

    @Transactional
    public ComandaResponse crear(CrearComandaRequest request) {
        Mesa mesa = mesaRepository.findById(request.mesaId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe la mesa con id " + request.mesaId()));

        if (comandaRepository.existsByMesaIdAndEstado(mesa.getId(), EstadoComanda.ABIERTA)) {
            throw new EstadoInvalidoException(
                    "La mesa " + mesa.getNumero() + " ya tiene una comanda abierta");
        }

        // Agrupa por producto: un producto repetido en el pedido se valida y se
        // descuenta por la suma de sus cantidades.
        Map<Producto, Integer> pedido = new LinkedHashMap<>();
        for (ItemRequest item : request.items()) {
            pedido.merge(buscarProducto(item.productoId()), item.cantidad(), Integer::sum);
        }

        // Todo o nada: si algun producto no alcanza, se lanza 409 antes de crear
        // la comanda o de descontar cualquier stock.
        stockService.consumir(pedido);

        Comanda comanda = new Comanda(mesa);
        pedido.forEach(comanda::agregarProducto);
        return DtoMapper.toComandaResponse(comandaRepository.save(comanda));
    }

    @Transactional
    public ComandaResponse agregarItem(Long comandaId, Long productoId, int cantidad) {
        Comanda comanda = buscarComanda(comandaId);
        if (!comanda.estaAbierta()) {
            throw new EstadoInvalidoException(
                    "La comanda " + comandaId + " esta cerrada y no admite items nuevos");
        }
        Producto producto = buscarProducto(productoId);
        stockService.consumir(Map.of(producto, cantidad));
        comanda.agregarProducto(producto, cantidad);
        return DtoMapper.toComandaResponse(comandaRepository.save(comanda));
    }

    @Transactional
    public ComandaResponse cerrar(Long comandaId) {
        Comanda comanda = buscarComanda(comandaId);
        if (!comanda.estaAbierta()) {
            throw new EstadoInvalidoException(
                    "La comanda " + comandaId + " ya esta cerrada");
        }
        // El total siempre lo calcula el backend, nunca el cliente.
        comanda.recalcularTotal();
        comanda.cerrar();
        return DtoMapper.toComandaResponse(comandaRepository.save(comanda));
    }

    private Comanda buscarComanda(Long id) {
        return comandaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe la comanda con id " + id));
    }

    private Producto buscarProducto(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el producto con id " + id));
    }
}
