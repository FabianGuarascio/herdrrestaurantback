package com.herdr.restaurant.service;

import com.herdr.restaurant.domain.CategoriaProducto;
import com.herdr.restaurant.repository.ProductoRepository;
import com.herdr.restaurant.web.dto.DtoMapper;
import com.herdr.restaurant.web.dto.ProductoResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductoService {

    private final ProductoRepository productoRepository;

    public ProductoService(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductoResponse> listar(CategoriaProducto categoria) {
        var productos = categoria == null
                ? productoRepository.findAllByOrderByIdAsc()
                : productoRepository.findByCategoriaOrderByIdAsc(categoria);
        return productos.stream().map(DtoMapper::toProductoResponse).toList();
    }
}
