package com.citafy.citafy.controller;

import com.citafy.citafy.model.Cliente;
import com.citafy.citafy.repository.ClienteRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/clientes")
public class ClienteController {

    private final ClienteRepository clienteRepository;

    public ClienteController(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    @ModelAttribute("cliente")
    public Cliente formulario() {
        return new Cliente();
    }

    @InitBinder("cliente")
    public void campos(WebDataBinder binder) {
        binder.setAllowedFields("id", "nombre", "telefono", "correo");
    }

    private Cliente clienteDeRecepcion(Long id) {
        return clienteRepository.findByIdAndUsuarioIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("clientes", clienteRepository.findByUsuarioIsNull());
        return "clientes/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo() {
        return "clientes/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("cliente", clienteDeRecepcion(id));
        return "clientes/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("cliente") Cliente cliente,
                          BindingResult result) {
        if (cliente.getId() != null) {
            clienteDeRecepcion(cliente.getId());
        }
        if (result.hasErrors()) {
            return "clientes/form";
        }
        clienteRepository.save(cliente);
        return "redirect:/clientes";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id) {
        clienteRepository.delete(clienteDeRecepcion(id));
        return "redirect:/clientes";
    }
}