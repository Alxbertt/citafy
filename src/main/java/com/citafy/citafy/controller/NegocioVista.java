package com.citafy.citafy.controller;

import com.citafy.citafy.model.TipoNegocio;
import com.citafy.citafy.model.Usuario;
import com.citafy.citafy.repository.NegocioRepository;
import com.citafy.citafy.repository.TipoNegocioRepository;
import com.citafy.citafy.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Sort;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

@ControllerAdvice
public class NegocioVista {

    static final String TIPO_NEGOCIO_SESION = "tipoNegocioId";

    private final TipoNegocioRepository tipoNegocioRepository;
    private final UsuarioRepository usuarios;
    private final NegocioRepository negocios;

    public NegocioVista(TipoNegocioRepository tipoNegocioRepository,
                        UsuarioRepository usuarios,
                        NegocioRepository negocios) {
        this.tipoNegocioRepository = tipoNegocioRepository;
        this.usuarios = usuarios;
        this.negocios = negocios;
    }

    @ModelAttribute
    public void agregarNegociosAlModelo(HttpSession sesion,
                                        HttpServletRequest request,
                                        Model modelo) {
        String correo = request.getRemoteUser();

        boolean mostrarMiNegocio = correo != null && (
                usuarios.findByCorreo(correo)
                        .map(u -> u.getUsoInicial() == Usuario.UsoInicial.NEGOCIO)
                        .orElse(false)
                || negocios.findByPropietarioCorreo(correo).isPresent());

        modelo.addAttribute("correoActual", correo);
        modelo.addAttribute("mostrarMiNegocio", mostrarMiNegocio);
        modelo.addAttribute("esRecepcion", request.isUserInRole("RECEPCION"));

        List<TipoNegocio> tipos = tipoNegocioRepository.findAll(Sort.by("id"));
        Long idGuardado = (Long) sesion.getAttribute(TIPO_NEGOCIO_SESION);

        TipoNegocio negocioActivo = tipos.stream()
                .filter(tipo -> tipo.getId().equals(idGuardado))
                .findFirst()
                .or(() -> tipos.stream()
                        .filter(tipo -> "Barbería".equals(tipo.getNombre()))
                        .findFirst())
                .orElse(tipos.isEmpty() ? null : tipos.getFirst());

        modelo.addAttribute("tiposNegocio", tipos);
        modelo.addAttribute("negocioActivo", negocioActivo);
    }
}