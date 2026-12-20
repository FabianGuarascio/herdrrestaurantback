package com.herdr.restaurant.domain;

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
import jakarta.persistence.Table;
import java.time.Instant;

/** Registro inmutable de un cambio de stock de un producto. */
@Entity
@Table(name = "movimiento_stock")
public class MovimientoStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TipoMovimiento tipo;

    /** Siempre positiva: el signo lo da el tipo. */
    @Column(nullable = false)
    private Integer cantidad;

    /** Stock del producto despues de aplicar el movimiento. */
    @Column(name = "stock_resultante", nullable = false)
    private Integer stockResultante;

    @Column(nullable = false)
    private Instant fecha;

    protected MovimientoStock() {
    }

    public MovimientoStock(Producto producto, TipoMovimiento tipo, int cantidad) {
        this.producto = producto;
        this.tipo = tipo;
        this.cantidad = cantidad;
        this.stockResultante = producto.getStock();
        this.fecha = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Producto getProducto() {
        return producto;
    }

    public TipoMovimiento getTipo() {
        return tipo;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public Integer getStockResultante() {
        return stockResultante;
    }

    public Instant getFecha() {
        return fecha;
    }
}
