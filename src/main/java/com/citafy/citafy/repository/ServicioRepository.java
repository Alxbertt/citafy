package com.citafy.citafy.repository;

import com.citafy.citafy.model.Negocio;
import com.citafy.citafy.model.Servicio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ServicioRepository extends JpaRepository<Servicio, Long> {

    List<Servicio> findByTipoNegocioIdAndNegocioIsNull(Long tipoNegocioId);

    List<Servicio> findByNegocio(Negocio negocio);

    Optional<Servicio> findByIdAndNegocio(Long id, Negocio negocio);
}