package com.herdr.restaurant.service;

import com.herdr.restaurant.domain.CategoriaProducto;
import com.herdr.restaurant.domain.MovimientoStock;
import com.herdr.restaurant.domain.Producto;
import com.herdr.restaurant.domain.TipoMovimiento;
import com.herdr.restaurant.repository.MovimientoStockRepository;
import com.herdr.restaurant.repository.ProductoRepository;
import com.herdr.restaurant.web.dto.DtoMapper;
import com.herdr.restaurant.web.dto.MovimientoStockResponse;
import com.herdr.restaurant.web.dto.ProductoResponse;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StockService {

    private final ProductoRepository productoRepository;
    private final MovimientoStockRepository movimientoRepository;

    public StockService(ProductoRepository productoRepository,
            MovimientoStockRepository movimientoRepository) {
        this.productoRepository = productoRepository;
        this.movimientoRepository = movimientoRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductoResponse> listar(CategoriaProducto categoria, boolean soloSinStock) {
        List<Producto> productos;
        if (soloSinStock && categoria != null) {
            productos = productoRepository.findByCategoriaAndStockOrderByIdAsc(categoria, 0);
        } else if (soloSinStock) {
            productos = productoRepository.findByStockOrderByIdAsc(0);
        } else if (categoria != null) {
            productos = productoRepository.findByCategoriaOrderByIdAsc(categoria);
        } else {
            productos = productoRepository.findAllByOrderByIdAsc();
        }
        return productos.stream().map(DtoMapper::toProductoResponse).toList();
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtener(Long productoId) {
        return DtoMapper.toProductoResponse(buscarProducto(productoId));
    }

    @Transactional
    public ProductoResponse ingresar(Long productoId, int cantidad) {
        Producto producto = buscarProducto(productoId);
        producto.ingresarStock(cantidad);
        movimientoRepository.save(
                new MovimientoStock(producto, TipoMovimiento.INGRESO, cantidad));
        return DtoMapper.toProductoResponse(producto);
    }

    @Transactional(readOnly = true)
    public List<MovimientoStockResponse> movimientos(Long productoId) {
        buscarProducto(productoId);
        return movimientoRepository.findByProductoIdOrderByFechaDescIdDesc(productoId).stream()
                .map(DtoMapper::toMovimientoResponse)
                .toList();
    }

    /**
     * Descuenta stock por una operacion de comanda. Todo o nada: primero verifica
     * TODOS los productos y solo si todos alcanzan descuenta alguno. Corre dentro
     * de la transaccion de la comanda, asi que cualquier fallo posterior tambien
     * revierte los descuentos.
     *
     * @param pedido cantidad total pedida por producto (ya agrupada)
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void consumir(Map<Producto, Integer> pedido) {
        pedido.forEach((producto, cantidad) -> {
            if (cantidad > producto.getStock()) {
                throw new StockInsuficienteException(
                        producto.getNombre(), producto.getStock(), cantidad);
            }
        });
        pedido.forEach((producto, cantidad) -> {
            producto.descontarStock(cantidad);
            movimientoRepository.save(
                    new MovimientoStock(producto, TipoMovimiento.CONSUMO, cantidad));
        });
    }

    private Producto buscarProducto(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el producto con id " + id));
    }
}
