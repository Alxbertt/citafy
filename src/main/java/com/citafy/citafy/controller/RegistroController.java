package com.citafy.citafy.controller;

import com.citafy.citafy.dto.RegistroForm;
import com.citafy.citafy.model.Usuario;
import com.citafy.citafy.repository.UsuarioRepository;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/registro")
public class RegistroController {

    private final UsuarioRepository usuarios;
    private final Pbkdf2PasswordEncoder encoder =
            Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();

    public RegistroController(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping
    public String mostrar(Model model) {
        model.addAttribute("registro",
                new RegistroForm("", "", "", Usuario.UsoInicial.CLIENTE));
        return "cuentas/registro";
    }

    @PostMapping
    public String registrar(
            @Valid @ModelAttribute("registro") RegistroForm form,
            BindingResult errores,
            RedirectAttributes avisos) {

        if (errores.hasErrors()) {
            return "cuentas/registro";
        }

        Usuario usuario = new Usuario(
                form.nombre(),
                form.correo(),
                encoder.encode(form.clave()),
                form.usoInicial()
        );

        try {
            usuarios.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException ex) {
            if (!usuarios.existsByCorreo(form.correo())) {
                throw ex;
            }

            errores.rejectValue("correo", "duplicado",
                    "Ya existe una cuenta con ese correo.");
            return "cuentas/registro";
        }

        avisos.addFlashAttribute("exito", "Tu cuenta se creó correctamente.");
        return "redirect:/registro";
    }
}