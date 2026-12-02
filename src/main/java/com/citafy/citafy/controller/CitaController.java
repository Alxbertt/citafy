package com.citafy.citafy.controller;

import com.citafy.citafy.model.*;
import com.citafy.citafy.repository.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.beans.PropertyEditorSupport;
import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class CitaController {

    private final CitaRepository citas;
    private final ClienteRepository clientes;
    private final ProfesionalRepository profesionales;
    private final ServicioRepository servicios;
    private final NegocioRepository negocios;

    public CitaController(CitaRepository citas, ClienteRepository clientes,
                          ProfesionalRepository profesionales, ServicioRepository servicios,
                          NegocioRepository negocios) {
        this.citas = citas;
        this.clientes = clientes;
        this.profesionales = profesionales;
        this.servicios = servicios;
        this.negocios = negocios;
    }

    @ModelAttribute("cita")
    public Cita formularioCita() {
        return new Cita();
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
                return getValue() == null ? "" : getValue().toString();
            }
        });
    }

    @ModelAttribute("agendaBase")
    public String agendaBase(HttpServletRequest request) {
        String ruta = request.getAttribute(
                HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE).toString();
        return ruta.startsWith("/citas") ? "/citas" : "/mi-negocio/agenda";
    }

    private Negocio ficha(String base, Principal sesion) {
        if (base.equals("/citas")) {
            return null;
        }
        return negocios.findByPropietarioCorreo(sesion.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping({"/citas", "/mi-negocio/agenda"})
    public String listar(
            @ModelAttribute(value = "agendaBase", binding = false) String base,
            Principal sesion,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) EstadoCita estado,
            @ModelAttribute(value = "negocioActivo", binding = false) TipoNegocio tipo,
            Model model) {

        Negocio negocio = ficha(base, sesion);
        List<Cita> agenda = negocio == null
                ? citas.findByServicioNegocioIsNullAndServicioTipoNegocioIdOrderByFechaHora(tipo.getId())
                : citas.findByServicioNegocioOrderByFechaHora(negocio);

        model.addAttribute("citas", agenda.stream()
                .filter(c -> fecha == null || c.getFechaHora().toLocalDate().equals(fecha))
                .filter(c -> estado == null || c.getEstado() == estado)
                .toList());
        model.addAttribute("estados", EstadoCita.values());
        model.addAttribute("fechaFiltro", fecha);
        model.addAttribute("estadoFiltro", estado);
        return "citas/lista";
    }

    @GetMapping("/citas/nueva")
    public String nueva(
            @ModelAttribute(value = "negocioActivo", binding = false) TipoNegocio tipo,
            Model model) {
        cargarListas(model, tipo);
        return "citas/formulario";
    }

    @PostMapping("/citas/guardar")
    @Transactional
    public String guardar(
            @Valid @ModelAttribute("cita") Cita cita,
            BindingResult resultado,
            @ModelAttribute(value = "negocioActivo", binding = false) TipoNegocio tipo,
            Model model, RedirectAttributes avisos) {

        if (cita.getCliente() != null && cita.getCliente().getUsuario() != null) {
            resultado.rejectValue("cliente", "invalido", "Seleccione un cliente de recepción.");
        }
        if (cita.getProfesional() != null
                && (cita.getProfesional().getNegocio() != null
                || !cita.getProfesional().getTipoNegocio().getId().equals(tipo.getId()))) {
            resultado.rejectValue("profesional", "negocio",
                    "El profesional no pertenece al negocio activo.");
        }
        if (cita.getServicio() != null
                && (cita.getServicio().getNegocio() != null
                || !cita.getServicio().getTipoNegocio().getId().equals(tipo.getId()))) {
            resultado.rejectValue("servicio", "negocio",
                    "El servicio no pertenece al negocio activo.");
        }
        if (cita.getFechaHora() != null && cita.getFechaHora().isBefore(LocalDateTime.now())) {
            resultado.rejectValue("fechaHora", "fecha.pasada",
                    "No se permiten citas en fechas u horas pasadas.");
        }

        if (!resultado.hasErrors()) {
            Long id = cita.getProfesional().getId();
            var profesional = profesionales.findOneByIdAndNegocio(id, null);
            LocalDateTime inicio = cita.getFechaHora();
            LocalDateTime fin = inicio.plusMinutes(cita.getServicio().getDuracionMinutos());

            if (profesional.isEmpty()
                    || citas.findByProfesionalId(id).stream().anyMatch(c -> c.ocupa(inicio, fin))) {
                resultado.rejectValue("fechaHora", "cita.solapada",
                        "El profesional ya tiene una cita en ese horario.");
            }
        }

        if (resultado.hasErrors()) {
            cargarListas(model, tipo);
            return "citas/formulario";
        }

        cita.setEstado(EstadoCita.PENDIENTE);
        cita.fijarDuracion();
        citas.save(cita);
        avisos.addFlashAttribute("mensaje", "Cita agendada correctamente.");
        return "redirect:/citas";
    }

    @PostMapping({"/citas/{id}/estado", "/mi-negocio/agenda/{id}/estado"})
    @Transactional
    public String cambiarEstado(
            @PathVariable Long id,
            @RequestParam("estado") EstadoCita nuevo,
            @ModelAttribute(value = "agendaBase", binding = false) String base,
            Principal sesion,
            @ModelAttribute(value = "negocioActivo", binding = false) TipoNegocio tipo,
            RedirectAttributes avisos) {

        Negocio negocio = ficha(base, sesion);
        Cita cita = citas.findOneByIdAndServicioNegocio(id, negocio)
                .filter(c -> negocio != null
                        || c.getServicio().getTipoNegocio().getId().equals(tipo.getId()))
                .orElse(null);

        if (cita == null) {
            avisos.addFlashAttribute("error", "La cita no existe en el negocio activo.");
            return "redirect:" + base;
        }

        EstadoCita actual = cita.getEstado();
        boolean valido =
                (actual == EstadoCita.PENDIENTE && nuevo == EstadoCita.CONFIRMADA)
                || (actual == EstadoCita.CONFIRMADA && nuevo == EstadoCita.COMPLETADA)
                || ((actual == EstadoCita.PENDIENTE || actual == EstadoCita.CONFIRMADA)
                    && nuevo == EstadoCita.CANCELADA);

        if (!valido) {
            avisos.addFlashAttribute("error", "No se permite realizar este cambio de estado.");
            return "redirect:" + base;
        }

        cita.setEstado(nuevo);
        citas.save(cita);
        avisos.addFlashAttribute("mensaje", "Estado de la cita actualizado correctamente.");
        return "redirect:" + base;
    }

    @GetMapping({"/citas/resumen", "/mi-negocio/agenda/resumen"})
    public String resumen(
            @ModelAttribute(value = "agendaBase", binding = false) String base,
            Principal sesion,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @ModelAttribute(value = "negocioActivo", binding = false) TipoNegocio tipo,
            Model model) {

        if (fecha == null) {
            fecha = LocalDate.now();
        }

        Negocio negocio = ficha(base, sesion);
        LocalDateTime inicio = fecha.atStartOfDay();
        LocalDateTime fin = fecha.plusDays(1).atStartOfDay();

        List<Cita> delDia = negocio == null
                ? citas.findByServicioNegocioIsNullAndServicioTipoNegocioIdAndFechaHoraGreaterThanEqualAndFechaHoraLessThan(
                        tipo.getId(), inicio, fin)
                : citas.findByServicioNegocioAndFechaHoraGreaterThanEqualAndFechaHoraLessThan(
                        negocio, inicio, fin);

        var equipo = negocio == null
                ? profesionales.findByTipoNegocioIdAndNegocioIsNull(tipo.getId())
                : profesionales.findByNegocio(negocio);

        Map<String, Long> porEstado = new LinkedHashMap<>();
        for (EstadoCita estado : EstadoCita.values()) {
            porEstado.put(estado.name(), 0L);
        }

        Map<Long, Long> porProfesional = new LinkedHashMap<>();
        for (var profesional : equipo) {
            porProfesional.put(profesional.getId(), 0L);
        }

        for (Cita cita : delDia) {
            porEstado.merge(cita.getEstado().name(), 1L, Long::sum);
            porProfesional.merge(cita.getProfesional().getId(), 1L, Long::sum);
        }

        model.addAttribute("fecha", fecha);
        model.addAttribute("total", delDia.size());
        model.addAttribute("porEstado", porEstado);
        model.addAttribute("porProfesional", porProfesional);
        model.addAttribute("profesionales", equipo);
        return "citas/resumen";
    }

    private void cargarListas(Model model, TipoNegocio tipo) {
        model.addAttribute("clientes", clientes.findByUsuarioIsNull());
        model.addAttribute("profesionales",
                profesionales.findByTipoNegocioIdAndNegocioIsNull(tipo.getId()));
        model.addAttribute("servicios",
                servicios.findByTipoNegocioIdAndNegocioIsNull(tipo.getId()));
    }
}