package com.herdr.restaurant.repository;

import com.herdr.restaurant.domain.MovimientoStock;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoStockRepository extends JpaRepository<MovimientoStock, Long> {

    /** Historial de un producto, mas reciente primero. */
    List<MovimientoStock> findByProductoIdOrderByFechaDescIdDesc(Long productoId);
}
