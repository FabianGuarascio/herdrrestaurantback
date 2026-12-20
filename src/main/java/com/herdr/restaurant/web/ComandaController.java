package com.herdr.restaurant.web;

import com.herdr.restaurant.domain.EstadoComanda;
import com.herdr.restaurant.service.ComandaService;
import com.herdr.restaurant.web.dto.AgregarItemRequest;
import com.herdr.restaurant.web.dto.ComandaResponse;
import com.herdr.restaurant.web.dto.CrearComandaRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/comandas")
public class ComandaController {

    private final ComandaService comandaService;

    public ComandaController(ComandaService comandaService) {
        this.comandaService = comandaService;
    }

    @GetMapping
    public List<ComandaResponse> listar(
            @RequestParam(required = false) Long mesaId,
            @RequestParam(required = false) EstadoComanda estado) {
        return comandaService.listar(mesaId, estado);
    }

    @GetMapping("/{id}")
    public ComandaResponse obtener(@PathVariable Long id) {
        return comandaService.obtener(id);
    }

    @PostMapping
    public ResponseEntity<ComandaResponse> crear(
            @Valid @RequestBody CrearComandaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(comandaService.crear(request));
    }

    @PostMapping("/{id}/items")
    public ResponseEntity<ComandaResponse> agregarItem(@PathVariable Long id,
            @Valid @RequestBody AgregarItemRequest request) {
        return ResponseEntity.ok(
                comandaService.agregarItem(id, request.productoId(), request.cantidad()));
    }

    @PostMapping("/{id}/cerrar")
    public ResponseEntity<ComandaResponse> cerrar(@PathVariable Long id) {
        return ResponseEntity.ok(comandaService.cerrar(id));
    }
}
