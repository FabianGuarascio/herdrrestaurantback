package com.herdr.restaurant.web;

import com.herdr.restaurant.service.MesaService;
import com.herdr.restaurant.web.dto.MesaResponse;
import com.herdr.restaurant.web.dto.OcuparMesaRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mesas")
public class MesaController {

    private final MesaService mesaService;

    public MesaController(MesaService mesaService) {
        this.mesaService = mesaService;
    }

    @GetMapping
    public List<MesaResponse> listar() {
        return mesaService.listar();
    }

    @GetMapping("/{id}")
    public MesaResponse obtener(@PathVariable Long id) {
        return mesaService.obtener(id);
    }

    @PostMapping("/{id}/ocupar")
    public ResponseEntity<MesaResponse> ocupar(@PathVariable Long id,
            @Valid @RequestBody OcuparMesaRequest request) {
        return ResponseEntity.ok(mesaService.ocupar(id, request.comensales()));
    }

    @PostMapping("/{id}/liberar")
    public ResponseEntity<MesaResponse> liberar(@PathVariable Long id) {
        return ResponseEntity.ok(mesaService.liberar(id));
    }
}
