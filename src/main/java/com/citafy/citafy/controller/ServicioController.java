package com.citafy.citafy.controller;

import com.citafy.citafy.model.Servicio;
import com.citafy.citafy.repository.NegocioRepository;
import com.citafy.citafy.repository.ServicioRepository;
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
@RequestMapping({"/servicios", "/mi-negocio/servicios"})
public class ServicioController extends CatalogoControllerBase {

    private final ServicioRepository repository;

    public ServicioController(ServicioRepository repository, NegocioRepository negocios) {
        super(negocios);
        this.repository = repository;
    }

    @ModelAttribute("servicio")
    public Servicio formulario() {
        return new Servicio();
    }

    @InitBinder("servicio")
    public void configurarCampos(WebDataBinder binder) {
        binder.setAllowedFields("nombre", "duracionMinutos", "precio");
    }

    @GetMapping
    public String listar(
            @ModelAttribute(value = "catalogo", binding = false) Catalogo catalogo,
            Model model) {

        model.addAttribute("servicios", catalogo.ficha() == null
                ? repository.findByTipoNegocioIdAndNegocioIsNull(catalogo.tipo().getId())
                : repository.findByNegocio(catalogo.ficha()));

        return "servicios/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo() {
        return "servicios/formulario";
    }

    @GetMapping("/editar/{id}")
    public String editar(
            @PathVariable Long id,
            @ModelAttribute(value = "catalogo", binding = false) Catalogo catalogo,
            Model model) {

        model.addAttribute("servicio", buscar(id, catalogo));
        model.addAttribute("idEdicion", id);
        return "servicios/formulario";
    }

    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("servicio") Servicio servicio,
            BindingResult resultado,
            @RequestParam(required = false) Long id,
            @ModelAttribute(value = "catalogo", binding = false) Catalogo catalogo,
            Model model) {

        Servicio existente = id == null ? new Servicio() : buscar(id, catalogo);

        if (resultado.hasErrors()) {
            model.addAttribute("idEdicion", id);
            return "servicios/formulario";
        }

        existente.setNombre(servicio.getNombre().trim());
        existente.setDuracionMinutos(servicio.getDuracionMinutos());
        existente.setPrecio(servicio.getPrecio());
        existente.setTipoNegocio(catalogo.tipo());
        existente.setNegocio(catalogo.ficha());
        repository.save(existente);

        return "redirect:" + catalogo.prefijo() + "/servicios";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(
            @PathVariable Long id,
            @ModelAttribute(value = "catalogo", binding = false) Catalogo catalogo,
            RedirectAttributes atributos) {

        Servicio servicio = buscar(id, catalogo);
        try {
            repository.delete(servicio);
            atributos.addFlashAttribute("mensaje", "Servicio eliminado correctamente.");
        } catch (DataIntegrityViolationException e) {
            atributos.addFlashAttribute("error",
                    "No se puede eliminar un servicio con citas asociadas.");
        }

        return "redirect:" + catalogo.prefijo() + "/servicios";
    }

    private Servicio buscar(Long id, Catalogo catalogo) {
        return repository.findByIdAndNegocio(id, catalogo.ficha())
                .filter(s -> catalogo.ficha() != null
                        || s.getTipoNegocio().getId().equals(catalogo.tipo().getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}