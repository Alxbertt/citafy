package com.citafy.citafy.controller;

import com.citafy.citafy.model.Cita;
import com.citafy.citafy.model.EstadoCita;
import com.citafy.citafy.model.TipoNegocio;
import com.citafy.citafy.repository.CitaRepository;
import com.citafy.citafy.repository.ClienteRepository;
import com.citafy.citafy.repository.ProfesionalRepository;
import com.citafy.citafy.repository.ServicioRepository;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.beans.PropertyEditorSupport;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/citas")
public class CitaController {

    private final CitaRepository citaRepository;
    private final ClienteRepository clienteRepository;
    private final ProfesionalRepository profesionalRepository;
    private final ServicioRepository servicioRepository;

    public CitaController(CitaRepository citaRepository,
                          ClienteRepository clienteRepository,
                          ProfesionalRepository profesionalRepository,
                          ServicioRepository servicioRepository) {
        this.citaRepository = citaRepository;
        this.clienteRepository = clienteRepository;
        this.profesionalRepository = profesionalRepository;
        this.servicioRepository = servicioRepository;
    }

    @InitBinder("cita")
    public void configurarCampos(WebDataBinder binder) {
        binder.setAllowedFields("cliente", "profesional", "servicio", "fechaHora", "notas");

        binder.registerCustomEditor(LocalDateTime.class, new PropertyEditorSupport() {
            @Override
            public void setAsText(String texto) {
                setValue(texto == null || texto.isBlank() ? null : LocalDateTime.parse(texto));
            }

            @Override
            public String getAsText() {
                Object valor = getValue();
                return valor == null ? "" : valor.toString();
            }
        });
    }

    @GetMapping
    public String listar(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) EstadoCita estado,
            @ModelAttribute(value = "negocioActivo", binding = false)
            TipoNegocio negocio, Model model) {

        model.addAttribute("citas", citaRepository.findAll().stream()
                .filter(c -> c.getServicio().getTipoNegocio().getId()
                        .equals(negocio.getId()))
                .filter(c -> fecha == null
                        || c.getFechaHora().toLocalDate().equals(fecha))
                .filter(c -> estado == null || c.getEstado() == estado)
                .sorted(Comparator.comparing(Cita::getFechaHora))
                .toList());

        model.addAttribute("estados", EstadoCita.values());
        model.addAttribute("fechaFiltro", fecha);
        model.addAttribute("estadoFiltro", estado);

        return "citas/lista";
    }

    @GetMapping("/nueva")
    public String nueva(
            @ModelAttribute(value = "negocioActivo", binding = false)
            TipoNegocio negocio, Model model) {

        model.addAttribute("cita", new Cita());
        cargarListas(model, negocio);
        return "citas/formulario";
    }

    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("cita") Cita cita,
            BindingResult resultado,
            @ModelAttribute(value = "negocioActivo", binding = false)
            TipoNegocio negocio,
            Model model, RedirectAttributes atributos) {

        if (cita.getProfesional() != null
                && (cita.getProfesional().getNegocio() != null
                || !cita.getProfesional().getTipoNegocio().getId().equals(negocio.getId()))) {
        resultado.rejectValue("profesional", "negocio",
            "El profesional no pertenece al negocio activo");
}

        if (cita.getServicio() != null
                && (cita.getServicio().getNegocio() != null
                || !cita.getServicio().getTipoNegocio().getId().equals(negocio.getId()))) {
        resultado.rejectValue("servicio", "negocio",
            "El servicio no pertenece al negocio activo");
}

        // Validar que la fecha y hora no sean pasadas
        if (cita.getFechaHora() != null
                && cita.getFechaHora().isBefore(LocalDateTime.now())) {
            resultado.rejectValue("fechaHora", "fecha.pasada",
                    "No se permiten citas en fechas u horas pasadas.");
        }

        // Validar que el profesional no tenga citas solapadas
        if (!resultado.hasErrors()) {
            LocalDateTime inicio = cita.getFechaHora();
            LocalDateTime fin = inicio.plusMinutes(
                    cita.getServicio().getDuracionMinutos());

            boolean solapada = citaRepository.findAll().stream()
                    .filter(c -> c.getProfesional().getId()
                            .equals(cita.getProfesional().getId()))
                    .filter(c -> c.getEstado() != EstadoCita.CANCELADA)
                    .anyMatch(c -> {
                        LocalDateTime inicioExistente = c.getFechaHora();
                        LocalDateTime finExistente = inicioExistente
                                .plusMinutes(c.getServicio().getDuracionMinutos());

                        return inicio.isBefore(finExistente)
                                && fin.isAfter(inicioExistente);
                    });

            if (solapada) {
                resultado.rejectValue("fechaHora", "cita.solapada",
                        "El profesional ya tiene una cita en ese horario.");
            }
        }

        if (resultado.hasErrors()) {
            cargarListas(model, negocio);
            return "citas/formulario";
        }

        cita.setEstado(EstadoCita.PENDIENTE);
        citaRepository.save(cita);
        atributos.addFlashAttribute("mensaje", "Cita agendada correctamente.");

        return "redirect:/citas";
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(
            @PathVariable("id") Long id,
            @RequestParam("estado") EstadoCita nuevoEstado,
            @ModelAttribute(value = "negocioActivo", binding = false)
            TipoNegocio negocio,
            RedirectAttributes atributos) {

        Cita cita = citaRepository.findById(id)
                .filter(c -> c.getServicio().getTipoNegocio()
                        .getId().equals(negocio.getId()))
                .orElse(null);

        if (cita == null) {
            atributos.addFlashAttribute("error",
                    "La cita no existe en el negocio activo.");
            return "redirect:/citas";
        }

        EstadoCita actual = cita.getEstado();

        boolean valido =
                (actual == EstadoCita.PENDIENTE
                        && nuevoEstado == EstadoCita.CONFIRMADA)
                || (actual == EstadoCita.CONFIRMADA
                        && nuevoEstado == EstadoCita.COMPLETADA)
                || ((actual == EstadoCita.PENDIENTE
                        || actual == EstadoCita.CONFIRMADA)
                        && nuevoEstado == EstadoCita.CANCELADA);

        if (!valido) {
            atributos.addFlashAttribute("error",
                    "No se permite realizar este cambio de estado.");
            return "redirect:/citas";
        }

        cita.setEstado(nuevoEstado);
        citaRepository.save(cita);
        atributos.addFlashAttribute("mensaje",
                "Estado de la cita actualizado correctamente.");

        return "redirect:/citas";
    }

    @GetMapping("/resumen")
    public String resumen(
            @RequestParam(value = "fecha", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @ModelAttribute(value = "negocioActivo", binding = false)
            TipoNegocio negocio, Model model) {

        if (fecha == null) {
            fecha = LocalDate.now();
        }

        List<Cita> citas = citaRepository
                .findByServicio_TipoNegocio_IdAndFechaHoraGreaterThanEqualAndFechaHoraLessThan(
                        negocio.getId(),
                        fecha.atStartOfDay(),
                        fecha.plusDays(1).atStartOfDay());

        Map<String, Long> porEstado = new LinkedHashMap<>();
        for (EstadoCita estado : EstadoCita.values()) {
            porEstado.put(estado.name(), 0L);
        }

        Map<Long, Long> porProfesional = new LinkedHashMap<>();
        var profesionales = profesionalRepository
                .findByTipoNegocioIdAndNegocioIsNull(negocio.getId());

        for (var profesional : profesionales) {
            porProfesional.put(profesional.getId(), 0L);
        }

        for (Cita cita : citas) {
            porEstado.merge(cita.getEstado().name(), 1L, Long::sum);
            porProfesional.merge(cita.getProfesional().getId(), 1L, Long::sum);
        }

        model.addAttribute("fecha", fecha);
        model.addAttribute("total", citas.size());
        model.addAttribute("porEstado", porEstado);
        model.addAttribute("porProfesional", porProfesional);
        model.addAttribute("profesionales", profesionales);

        return "citas/resumen";
    }

    private void cargarListas(Model model, TipoNegocio negocio) {
        model.addAttribute("clientes", clienteRepository.findAll());
        model.addAttribute("profesionales",
                profesionalRepository.findByTipoNegocioIdAndNegocioIsNull(negocio.getId()));
        model.addAttribute("servicios",
                servicioRepository.findByTipoNegocioIdAndNegocioIsNull(negocio.getId()));
    }
}