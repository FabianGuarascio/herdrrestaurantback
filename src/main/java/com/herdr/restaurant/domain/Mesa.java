package com.herdr.restaurant.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "mesa")
public class Mesa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Integer numero;

    @Column(nullable = false)
    private Integer capacidad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private EstadoMesa estado = EstadoMesa.LIBRE;

    @Column(nullable = false)
    private Integer comensales = 0;

    protected Mesa() {
    }

    public Mesa(Integer numero, Integer capacidad) {
        this.numero = numero;
        this.capacidad = capacidad;
        this.estado = EstadoMesa.LIBRE;
        this.comensales = 0;
    }

    public void ocupar(int comensales) {
        this.estado = EstadoMesa.OCUPADA;
        this.comensales = comensales;
    }

    public void liberar() {
        this.estado = EstadoMesa.LIBRE;
        this.comensales = 0;
    }

    public boolean estaOcupada() {
        return this.estado == EstadoMesa.OCUPADA;
    }

    public Long getId() {
        return id;
    }

    public Integer getNumero() {
        return numero;
    }

    public Integer getCapacidad() {
        return capacidad;
    }

    public EstadoMesa getEstado() {
        return estado;
    }

    public Integer getComensales() {
        return comensales;
    }
}
