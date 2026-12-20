package com.herdr.restaurant.repository;

import com.herdr.restaurant.domain.CategoriaProducto;
import com.herdr.restaurant.domain.Producto;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    List<Producto> findAllByOrderByIdAsc();

    List<Producto> findByCategoriaOrderByIdAsc(CategoriaProducto categoria);

    List<Producto> findByStockOrderByIdAsc(Integer stock);

    List<Producto> findByCategoriaAndStockOrderByIdAsc(CategoriaProducto categoria,
            Integer stock);
}
