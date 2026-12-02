package com.citafy.citafy.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record NegocioForm(
        @NotBlank(message = "Escribe el nombre del negocio.")
        @Size(max = 100, message = "El nombre admite hasta 100 caracteres.")
        String nombre,

        @NotNull(message = "Selecciona una categoría.")
        Long tipoId,

        @NotBlank(message = "Escribe la ubicación.")
        @Size(max = 180, message = "La ubicación admite hasta 180 caracteres.")
        String ubicacion
) {}