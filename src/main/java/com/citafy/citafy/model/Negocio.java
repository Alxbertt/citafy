package com.citafy.citafy.model;

import jakarta.persistence.*;

@Entity
@Table(name = "negocios")
public class Negocio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "propietario_id", nullable = false, unique = true)
    private Usuario propietario;

    @ManyToOne(optional = false)
    private TipoNegocio tipo;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 180)
    private String ubicacion;

    @Column(nullable = false)
    private boolean publicado;

    protected Negocio() {}

    public Negocio(Usuario propietario) {
        this.propietario = propietario;
    }

    public void editar(String nombre, TipoNegocio tipo, String ubicacion) {
        this.nombre = nombre.strip();
        this.tipo = tipo;
        this.ubicacion = ubicacion.strip();
    }

    public void publicar() {
        publicado = true;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public TipoNegocio getTipo() {
        return tipo;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public boolean isPublicado() {
        return publicado;
    }
}