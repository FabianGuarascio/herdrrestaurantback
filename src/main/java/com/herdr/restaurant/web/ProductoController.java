package com.herdr.restaurant.web;

import com.herdr.restaurant.domain.CategoriaProducto;
import com.herdr.restaurant.service.ProductoService;
import com.herdr.restaurant.web.dto.ProductoResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping
    public List<ProductoResponse> listar(
            @RequestParam(required = false) CategoriaProducto categoria) {
        return productoService.listar(categoria);
    }
}
