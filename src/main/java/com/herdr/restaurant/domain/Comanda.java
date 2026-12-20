package com.herdr.restaurant.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Entity
@Table(name = "comanda")
public class Comanda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "mesa_id", nullable = false)
    private Mesa mesa;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private EstadoComanda estado = EstadoComanda.ABIERTA;

    @OneToMany(mappedBy = "comanda", cascade = CascadeType.ALL, orphanRemoval = true,
            fetch = FetchType.EAGER)
    @OrderBy("id ASC")
    private List<ComandaItem> items = new ArrayList<>();

    /**
     * Total calculado por el backend. Se persiste para que una comanda cerrada
     * conserve su valor historico, pero se recalcula en cada modificacion.
     */
    @Column(nullable = false)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(name = "creada_en", nullable = false)
    private Instant creadaEn = Instant.now();

    protected Comanda() {
    }

    public Comanda(Mesa mesa) {
        this.mesa = mesa;
        this.estado = EstadoComanda.ABIERTA;
        this.creadaEn = Instant.now();
        this.total = BigDecimal.ZERO;
    }

    /**
     * Agrega un producto acumulando la cantidad sobre el item existente si el
     * producto ya figura en la comanda, en vez de duplicar la fila.
     */
    public void agregarProducto(Producto producto, int cantidad) {
        Optional<ComandaItem> existente = items.stream()
                .filter(item -> item.getProducto().getId().equals(producto.getId()))
                .findFirst();
        if (existente.isPresent()) {
            existente.get().sumarCantidad(cantidad);
        } else {
            items.add(new ComandaItem(this, producto, cantidad));
        }
        recalcularTotal();
    }

    public void recalcularTotal() {
        this.total = items.stream()
                .map(ComandaItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void cerrar() {
        this.estado = EstadoComanda.CERRADA;
    }

    public boolean estaAbierta() {
        return this.estado == EstadoComanda.ABIERTA;
    }

    public Long getId() {
        return id;
    }

    public Mesa getMesa() {
        return mesa;
    }

    public EstadoComanda getEstado() {
        return estado;
    }

    public List<ComandaItem> getItems() {
        return items;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public Instant getCreadaEn() {
        return creadaEn;
    }
}
