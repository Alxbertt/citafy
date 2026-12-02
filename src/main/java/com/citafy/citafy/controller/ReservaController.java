package com.citafy.citafy.controller;

import com.citafy.citafy.model.*;
import com.citafy.citafy.repository.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.ArrayList;

import java.security.Principal;
import java.time.LocalDateTime;

@Controller
public class ReservaController {

    private final NegocioRepository negocios;
    private final UsuarioRepository usuarios;
    private final ClienteRepository clientes;
    private final ProfesionalRepository profesionales;
    private final ServicioRepository servicios;
    private final CitaRepository citas;

    public ReservaController(NegocioRepository negocios, UsuarioRepository usuarios,
                             ClienteRepository clientes, ProfesionalRepository profesionales,
                             ServicioRepository servicios, CitaRepository citas) {
        this.negocios = negocios;
        this.usuarios = usuarios;
        this.clientes = clientes;
        this.profesionales = profesionales;
        this.servicios = servicios;
        this.citas = citas;
    }

    public record ReservaForm(
            @NotNull Long profesionalId,
            @NotNull Long servicioId,
            @NotNull @Future
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaHora,
            @NotBlank @Size(max = 40) String telefono) {}

    private Negocio publicado(Long id) {
        return negocios.findByIdAndPublicadoTrue(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private String formulario(Negocio negocio, Model model) {
        model.addAttribute("negocio", negocio);
        model.addAttribute("profesionales", profesionales.findByNegocio(negocio));
        model.addAttribute("servicios", servicios.findByNegocio(negocio));
        return "citas/reservar";
    }

    @GetMapping("/negocios/{id}/reservar")
    public String nueva(@PathVariable Long id, Principal sesion, Model model) {
        String telefono = clientes.findByUsuarioCorreo(sesion.getName())
                .map(Cliente::getTelefono)
                .orElse("");

        model.addAttribute("form", new ReservaForm(null, null, null, telefono));
        return formulario(publicado(id), model);
    }

    @PostMapping("/negocios/{id}/reservar")
    @Transactional
    public String reservar(@PathVariable Long id,
                           @Valid @ModelAttribute("form") ReservaForm form,
                           BindingResult errores, Principal sesion,
                           Model model, RedirectAttributes avisos) {
        Negocio negocio = publicado(id);

        if (errores.hasErrors()) {
            return formulario(negocio, model);
        }

        Usuario usuario = usuarios.findOneByCorreo(sesion.getName()).orElseThrow();
        var profesional = profesionales.findOneByIdAndNegocio(form.profesionalId(), negocio);
        var servicio = servicios.findByIdAndNegocio(form.servicioId(), negocio);

        if (profesional.isEmpty() || servicio.isEmpty()) {
            errores.reject("catalogo", "Elige un profesional y un servicio de este negocio.");
            return formulario(negocio, model);
        }

        LocalDateTime inicio = form.fechaHora();
        LocalDateTime fin = inicio.plusMinutes(servicio.get().getDuracionMinutos());

        if (!inicio.isAfter(LocalDateTime.now())
                || citas.findByProfesionalId(form.profesionalId()).stream()
                        .anyMatch(c -> c.ocupa(inicio, fin))) {
            errores.reject("horario", "El horario ya no está disponible. Elige otro.");
            return formulario(negocio, model);
        }

        String telefono = form.telefono().strip();
        Cliente cliente = clientes.findByUsuarioCorreo(sesion.getName())
                .orElseGet(() -> new Cliente(usuario, telefono));
        cliente.setTelefono(telefono);

        Cita cita = new Cita();
        cita.setCliente(clientes.save(cliente));
        cita.setProfesional(profesional.get());
        cita.setServicio(servicio.get());
        cita.setFechaHora(inicio);
        cita.fijarDuracion();
        citas.save(cita);

        avisos.addFlashAttribute("mensaje", "Cita reservada correctamente.");
        return "redirect:/mis-citas";
    }

    @GetMapping("/mis-citas")
    public String misCitas(Principal sesion, Model model) {
        var reservas = citas.findByClienteUsuarioCorreoOrderByFechaHoraDesc(sesion.getName());
        var proximas = new ArrayList<Cita>();
        var historial = new ArrayList<Cita>();
        LocalDateTime ahora = LocalDateTime.now();

        for (Cita cita : reservas) {
            if (cita.getEstado() == EstadoCita.CONFIRMADA) {
                continue;
            }

            if (cita.getEstado() == EstadoCita.PENDIENTE
                    && !cita.getFechaHora().isBefore(ahora)) {
                proximas.add(cita);
            } else {
                historial.add(cita);
            }
        }

        model.addAttribute("proximas", proximas.reversed());
        model.addAttribute("historial", historial);
        return "citas/mis-citas";
    }
}