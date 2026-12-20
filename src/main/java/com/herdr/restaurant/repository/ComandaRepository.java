package com.herdr.restaurant.repository;

import com.herdr.restaurant.domain.Comanda;
import com.herdr.restaurant.domain.EstadoComanda;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComandaRepository extends JpaRepository<Comanda, Long> {

    List<Comanda> findAllByOrderByIdAsc();

    List<Comanda> findByMesaIdOrderByIdAsc(Long mesaId);

    List<Comanda> findByEstadoOrderByIdAsc(EstadoComanda estado);

    List<Comanda> findByMesaIdAndEstadoOrderByIdAsc(Long mesaId, EstadoComanda estado);

    Optional<Comanda> findFirstByMesaIdAndEstado(Long mesaId, EstadoComanda estado);

    boolean existsByMesaIdAndEstado(Long mesaId, EstadoComanda estado);
}
