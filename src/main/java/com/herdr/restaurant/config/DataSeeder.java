package com.herdr.restaurant.config;

import com.herdr.restaurant.domain.CategoriaProducto;
import com.herdr.restaurant.domain.Mesa;
import com.herdr.restaurant.domain.Producto;
import com.herdr.restaurant.repository.MesaRepository;
import com.herdr.restaurant.repository.ProductoRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carga los datos iniciales de API-CONTRACT.md solo si la base esta vacia.
 * Cada tabla se evalua por separado, asi que es idempotente entre arranques.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private final MesaRepository mesaRepository;
    private final ProductoRepository productoRepository;

    public DataSeeder(MesaRepository mesaRepository, ProductoRepository productoRepository) {
        this.mesaRepository = mesaRepository;
        this.productoRepository = productoRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        sembrarMesas();
        sembrarProductos();
    }

    private void sembrarMesas() {
        if (mesaRepository.count() > 0) {
            return;
        }
        mesaRepository.saveAll(List.of(
                new Mesa(1, 2),
                new Mesa(2, 2),
                new Mesa(3, 4),
                new Mesa(4, 4),
                new Mesa(5, 6),
                new Mesa(6, 6)));
    }

    private void sembrarProductos() {
        if (productoRepository.count() > 0) {
            return;
        }
        productoRepository.saveAll(List.of(
                new Producto("Coca-Cola", CategoriaProducto.BEBIDA, new BigDecimal("1500.0")),
                new Producto("Agua mineral", CategoriaProducto.BEBIDA, new BigDecimal("1200.0")),
                new Producto("Cerveza artesanal", CategoriaProducto.BEBIDA,
                        new BigDecimal("2800.0")),
                new Producto("Milanesa con papas", CategoriaProducto.COMIDA,
                        new BigDecimal("8500.0")),
                new Producto("Ravioles de ricota", CategoriaProducto.COMIDA,
                        new BigDecimal("7800.0")),
                new Producto("Ensalada C\u00e9sar", CategoriaProducto.COMIDA,
                        new BigDecimal("6200.0"))));
    }
}
