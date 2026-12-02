package com.citafy.citafy.controller;

import com.citafy.citafy.repository.NegocioRepository;
import com.citafy.citafy.repository.ProfesionalRepository;
import com.citafy.citafy.repository.ServicioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/negocios")
public class DirectorioController {

    private final NegocioRepository negocios;
    private final ServicioRepository servicios;
    private final ProfesionalRepository profesionales;

    public DirectorioController(NegocioRepository negocios,
                               ServicioRepository servicios,
                               ProfesionalRepository profesionales) {
        this.negocios = negocios;
        this.servicios = servicios;
        this.profesionales = profesionales;
    }

    @GetMapping
    public String listar(
            @RequestParam(defaultValue = "") String nombre,
            @RequestParam(required = false) Long tipoId,
            Model model) {

        String texto = nombre.strip();

        model.addAttribute("nombre", texto);
        model.addAttribute("tipoId", tipoId);
        model.addAttribute("negocios", negocios.buscarPublicados(texto, tipoId));

        return "negocios/publicados";
    }

    @GetMapping("/{id}")
    public String ficha(@PathVariable Long id, Model model) {
        var negocio = negocios.findByIdAndPublicadoTrue(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        model.addAttribute("negocio", negocio);
        model.addAttribute("servicios", servicios.findByNegocio(negocio));
        model.addAttribute("profesionales", profesionales.findByNegocio(negocio));

        return "negocios/ficha";
    }
}