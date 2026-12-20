package com.herdr.restaurant.service;

import com.herdr.restaurant.domain.Comanda;
import com.herdr.restaurant.domain.EstadoComanda;
import com.herdr.restaurant.domain.Mesa;
import com.herdr.restaurant.repository.ComandaRepository;
import com.herdr.restaurant.repository.MesaRepository;
import com.herdr.restaurant.web.dto.DtoMapper;
import com.herdr.restaurant.web.dto.MesaResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MesaService {

    private final MesaRepository mesaRepository;
    private final ComandaRepository comandaRepository;

    public MesaService(MesaRepository mesaRepository, ComandaRepository comandaRepository) {
        this.mesaRepository = mesaRepository;
        this.comandaRepository = comandaRepository;
    }

    @Transactional(readOnly = true)
    public List<MesaResponse> listar() {
        return mesaRepository.findAllByOrderByNumeroAsc().stream()
                .map(this::conComandaAbierta)
                .toList();
    }

    @Transactional(readOnly = true)
    public MesaResponse obtener(Long id) {
        return conComandaAbierta(buscarMesa(id));
    }

    @Transactional
    public MesaResponse ocupar(Long id, int comensales) {
        Mesa mesa = buscarMesa(id);
        if (mesa.estaOcupada()) {
            throw new EstadoInvalidoException(
                    "La mesa " + mesa.getNumero() + " ya esta ocupada");
        }
        if (comensales > mesa.getCapacidad()) {
            throw new DatosInvalidosException(
                    "La mesa " + mesa.getNumero() + " tiene capacidad para "
                            + mesa.getCapacidad() + " comensales");
        }
        mesa.ocupar(comensales);
        return conComandaAbierta(mesaRepository.save(mesa));
    }

    @Transactional
    public MesaResponse liberar(Long id) {
        Mesa mesa = buscarMesa(id);
        if (!mesa.estaOcupada()) {
            throw new EstadoInvalidoException(
                    "La mesa " + mesa.getNumero() + " ya esta libre");
        }
        if (comandaRepository.existsByMesaIdAndEstado(mesa.getId(), EstadoComanda.ABIERTA)) {
            throw new EstadoInvalidoException(
                    "La mesa " + mesa.getNumero() + " tiene una comanda abierta. "
                            + "Hay que cerrarla antes de liberar la mesa");
        }
        mesa.liberar();
        return conComandaAbierta(mesaRepository.save(mesa));
    }

    /** Uso interno de ComandaService: la entidad, no el DTO. */
    @Transactional(readOnly = true)
    public Mesa buscarMesa(Long id) {
        return mesaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe la mesa con id " + id));
    }

    private MesaResponse conComandaAbierta(Mesa mesa) {
        Long comandaAbiertaId = comandaRepository
                .findFirstByMesaIdAndEstado(mesa.getId(), EstadoComanda.ABIERTA)
                .map(Comanda::getId)
                .orElse(null);
        return DtoMapper.toMesaResponse(mesa, comandaAbiertaId);
    }
}
