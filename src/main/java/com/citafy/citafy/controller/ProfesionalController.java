package com.citafy.citafy.controller;

import com.citafy.citafy.model.Profesional;
import com.citafy.citafy.repository.NegocioRepository;
import com.citafy.citafy.repository.ProfesionalRepository;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping({"/profesionales", "/mi-negocio/profesionales"})
public class ProfesionalController extends CatalogoControllerBase {

    private final ProfesionalRepository repository;

    public ProfesionalController(ProfesionalRepository repository, NegocioRepository negocios) {
        super(negocios);
        this.repository = repository;
    }

    @ModelAttribute("profesional")
    public Profesional formulario() {
        return new Profesional();
    }

    @InitBinder("profesional")
    public void configurarCampos(WebDataBinder binder) {
        binder.setAllowedFields("nombre", "especialidad");
    }

    @GetMapping
    public String listar(
            @ModelAttribute(value = "catalogo", binding = false) Catalogo catalogo,
            Model model) {

        model.addAttribute("profesionales", catalogo.ficha() == null
                ? repository.findByTipoNegocioIdAndNegocioIsNull(catalogo.tipo().getId())
                : repository.findByNegocio(catalogo.ficha()));

        return "profesionales/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo() {
        return "profesionales/formulario";
    }

    @GetMapping("/editar/{id}")
    public String editar(
            @PathVariable Long id,
            @ModelAttribute(value = "catalogo", binding = false) Catalogo catalogo,
            Model model) {

        model.addAttribute("profesional", buscar(id, catalogo));
        model.addAttribute("idEdicion", id);
        return "profesionales/formulario";
    }

    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("profesional") Profesional profesional,
            BindingResult resultado,
            @RequestParam(required = false) Long id,
            @ModelAttribute(value = "catalogo", binding = false) Catalogo catalogo,
            Model model) {

        Profesional existente = id == null ? new Profesional() : buscar(id, catalogo);

        if (resultado.hasErrors()) {
            model.addAttribute("idEdicion", id);
            return "profesionales/formulario";
        }

        existente.setNombre(profesional.getNombre().trim());
        existente.setEspecialidad(profesional.getEspecialidad().trim());
        existente.setTipoNegocio(catalogo.tipo());
        existente.setNegocio(catalogo.ficha());
        repository.save(existente);

        return "redirect:" + catalogo.prefijo() + "/profesionales";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(
            @PathVariable Long id,
            @ModelAttribute(value = "catalogo", binding = false) Catalogo catalogo,
            RedirectAttributes atributos) {

        Profesional profesional = buscar(id, catalogo);
        try {
            repository.delete(profesional);
            atributos.addFlashAttribute("mensaje", "Profesional eliminado correctamente.");
        } catch (DataIntegrityViolationException e) {
            atributos.addFlashAttribute("error",
                    "No se puede eliminar un profesional con citas asociadas.");
        }

        return "redirect:" + catalogo.prefijo() + "/profesionales";
    }

    private Profesional buscar(Long id, Catalogo catalogo) {
        return repository.findByIdAndNegocio(id, catalogo.ficha())
                .filter(p -> catalogo.ficha() != null
                        || p.getTipoNegocio().getId().equals(catalogo.tipo().getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}