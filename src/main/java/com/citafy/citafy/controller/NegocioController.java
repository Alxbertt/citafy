package com.citafy.citafy.controller;

import com.citafy.citafy.dto.NegocioForm;
import com.citafy.citafy.model.Negocio;
import com.citafy.citafy.repository.NegocioRepository;
import com.citafy.citafy.repository.TipoNegocioRepository;
import com.citafy.citafy.repository.UsuarioRepository;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
public class NegocioController {

    private final NegocioRepository negocios;
    private final UsuarioRepository usuarios;
    private final TipoNegocioRepository tipos;

    public NegocioController(NegocioRepository negocios,
                             UsuarioRepository usuarios,
                             TipoNegocioRepository tipos) {
        this.negocios = negocios;
        this.usuarios = usuarios;
        this.tipos = tipos;
    }

    @GetMapping("/negocios")
    public String publicados(Model model) {
        model.addAttribute("negocios", negocios.findByPublicadoTrueOrderByNombreAscIdAsc());
        return "negocios/publicados";
    }

    @GetMapping("/mi-negocio")
    public String configurar(Principal sesion, Model model) {
        var ficha = negocios.findByPropietarioCorreo(sesion.getName());

        model.addAttribute("ficha", ficha.orElse(null));
        model.addAttribute("form", ficha.map(n ->
                new NegocioForm(n.getNombre(), n.getTipo().getId(), n.getUbicacion()))
                .orElse(new NegocioForm("", null, "")));

        return "negocios/configurar";
    }

    @PostMapping("/mi-negocio")
    @Transactional
    public String guardar(
            @Valid @ModelAttribute("form") NegocioForm form,
            BindingResult errores,
            Principal sesion,
            Model model,
            @RequestParam(defaultValue = "false") boolean publicar,
            RedirectAttributes avisos) {

        var propietario = usuarios.findOneByCorreo(sesion.getName()).orElseThrow();
        var previa = negocios.findByPropietarioCorreo(sesion.getName());
        var tipo = form.tipoId() == null ? null : tipos.findById(form.tipoId()).orElse(null);

        if (form.tipoId() != null && tipo == null) {
            errores.rejectValue("tipoId", "invalido", "Selecciona una categoría existente.");
        }

        if (publicar && previa.isEmpty()) {
            errores.reject("sinBorrador", "Guarda primero la ficha como borrador.");
        }

        if (errores.hasErrors()) {
            model.addAttribute("ficha", previa.orElse(null));
            return "negocios/configurar";
        }

        var negocio = previa.orElseGet(() -> new Negocio(propietario));
        negocio.editar(form.nombre(), tipo, form.ubicacion());

        if (publicar) {
            negocio.publicar();
        }

        negocios.save(negocio);

        avisos.addFlashAttribute("aviso", negocio.isPublicado()
                ? "Ficha pública actualizada."
                : "Borrador guardado.");

        return "redirect:/mi-negocio";
    }
}