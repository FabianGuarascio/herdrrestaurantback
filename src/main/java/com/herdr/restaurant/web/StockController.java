package com.herdr.restaurant.web;

import com.herdr.restaurant.domain.CategoriaProducto;
import com.herdr.restaurant.service.StockService;
import com.herdr.restaurant.web.dto.IngresoStockRequest;
import com.herdr.restaurant.web.dto.MovimientoStockResponse;
import com.herdr.restaurant.web.dto.ProductoResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stock")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping
    public List<ProductoResponse> listar(
            @RequestParam(required = false) CategoriaProducto categoria,
            @RequestParam(required = false, defaultValue = "false") boolean soloSinStock) {
        return stockService.listar(categoria, soloSinStock);
    }

    @GetMapping("/{productoId}")
    public ProductoResponse obtener(@PathVariable Long productoId) {
        return stockService.obtener(productoId);
    }

    @PostMapping("/{productoId}/ingreso")
    public ProductoResponse ingresar(@PathVariable Long productoId,
            @Valid @RequestBody IngresoStockRequest request) {
        return stockService.ingresar(productoId, request.cantidad());
    }

    @GetMapping("/{productoId}/movimientos")
    public List<MovimientoStockResponse> movimientos(@PathVariable Long productoId) {
        return stockService.movimientos(productoId);
    }
}
