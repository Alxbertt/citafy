package com.citafy.citafy.repository;

import com.citafy.citafy.model.Negocio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NegocioRepository extends JpaRepository<Negocio, Long> {

    Optional<Negocio> findByPropietarioCorreo(String correo);

    List<Negocio> findByPublicadoTrueOrderByNombreAscIdAsc();
}