package com.citafy.citafy.dto;

import com.citafy.citafy.model.Usuario.UsoInicial;
import jakarta.validation.constraints.*;
import java.util.Locale;

public record RegistroForm(
        @NotBlank @Size(max = 100) String nombre,
        @NotBlank @Email @Size(max = 254) String correo,
        @NotBlank @Size(min = 8, max = 128) String clave,
        @NotNull UsoInicial usoInicial) {

    public RegistroForm {
        if (nombre != null) {
            nombre = nombre.strip();
        }
        if (correo != null) {
            correo = correo.strip().toLowerCase(Locale.ROOT);
        }
    }
}