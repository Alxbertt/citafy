package com.citafy.citafy.model;

import jakarta.persistence.*;

@Entity
@Table(name = "usuarios")
public class Usuario {

    public enum UsoInicial { CLIENTE, NEGOCIO }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, unique = true, length = 254)
    private String correo;

    @Column(name = "clave_hash", nullable = false)
    private String claveHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "uso_inicial", nullable = false)
    private UsoInicial usoInicial;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean recepcion;

    public boolean isRecepcion() {
        return recepcion;
    }

    public String getCorreo() {
        return correo;
    }

    public String getClaveHash() {
        return claveHash;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public UsoInicial getUsoInicial() {
        return usoInicial;
    }

    protected Usuario() {}

    public Usuario(String nombre, String correo, String claveHash, UsoInicial usoInicial) {
        this.nombre = nombre;
        this.correo = correo;
        this.claveHash = claveHash;
        this.usoInicial = usoInicial;
    }
}