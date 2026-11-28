package com.ispc.nexusdigital.api;

public class PerfilRequest {
    private String nombre;
    private String apellido;
    private String email;

    public PerfilRequest(String nombre, String apellido, String email) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.email = email;
    }
}
