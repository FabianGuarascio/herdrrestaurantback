package com.herdr.restaurant.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "producto")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private CategoriaProducto categoria;

    @Column(nullable = false)
    private BigDecimal precio;

    /**
     * Unidades disponibles. La columna es nullable para que Hibernate pueda
     * agregarla sobre una base v1 existente (SQLite no admite ADD COLUMN NOT NULL
     * sin default); DataSeeder completa los nulos y el getter los ve como 0.
     */
    @Column
    private Integer stock;

    protected Producto() {
    }

    public Producto(String nombre, CategoriaProducto categoria, BigDecimal precio) {
        this.nombre = nombre;
        this.categoria = categoria;
        this.precio = precio;
        this.stock = 0;
    }

    public Producto(String nombre, CategoriaProducto categoria, BigDecimal precio, int stock) {
        this(nombre, categoria, precio);
        this.stock = stock;
    }

    /** Descuenta unidades. Nunca deja el stock negativo. */
    public void descontarStock(int cantidad) {
        if (cantidad < 1) {
            throw new IllegalArgumentException("La cantidad a descontar debe ser al menos 1");
        }
        if (cantidad > getStock()) {
            throw new IllegalStateException("El stock de " + nombre + " no puede quedar negativo");
        }
        this.stock = getStock() - cantidad;
    }

    /** Suma unidades por una reposicion manual. */
    public void ingresarStock(int cantidad) {
        if (cantidad < 1) {
            throw new IllegalArgumentException("La cantidad a ingresar debe ser al menos 1");
        }
        this.stock = getStock() + cantidad;
    }

    /** Solo para el seeder: inicializa el stock de un producto que todavia no tiene. */
    public void inicializarStock(int stockInicial) {
        if (this.stock == null) {
            this.stock = stockInicial;
        }
    }

    public boolean tieneStockSinInicializar() {
        return stock == null;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public CategoriaProducto getCategoria() {
        return categoria;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public int getStock() {
        return stock == null ? 0 : stock;
    }
}
