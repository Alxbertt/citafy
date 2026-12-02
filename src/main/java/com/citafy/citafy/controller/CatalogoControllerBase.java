package com.citafy.citafy.controller;

import com.citafy.citafy.model.Negocio;
import com.citafy.citafy.model.TipoNegocio;
import com.citafy.citafy.repository.NegocioRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerMapping;

import java.security.Principal;

public abstract class CatalogoControllerBase {

    private final NegocioRepository negocios;

    protected CatalogoControllerBase(NegocioRepository negocios) {
        this.negocios = negocios;
    }

    public record Catalogo(Negocio ficha, TipoNegocio tipo, String prefijo) {}

    @ModelAttribute("catalogo")
    public Catalogo catalogo(HttpServletRequest request, Principal sesion, Model model) {
        String ruta = request.getAttribute(
                HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE).toString();

        if (ruta.startsWith("/mi-negocio/")) {
            Negocio ficha = negocios.findByPropietarioCorreo(sesion.getName())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Primero guarda la ficha de tu negocio."));

            return new Catalogo(ficha, ficha.getTipo(), "/mi-negocio");
        }

        TipoNegocio tipo = (TipoNegocio) model.getAttribute("negocioActivo");
        return new Catalogo(null, tipo, "");
    }
}