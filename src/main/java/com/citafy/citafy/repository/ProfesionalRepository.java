package com.citafy.citafy.repository;

import com.citafy.citafy.model.Negocio;
import com.citafy.citafy.model.Profesional;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface ProfesionalRepository extends JpaRepository<Profesional, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Profesional> findOneByIdAndNegocio(Long id, Negocio negocio);

    List<Profesional> findByTipoNegocioIdAndNegocioIsNull(Long tipoNegocioId);

    List<Profesional> findByNegocio(Negocio negocio);

    Optional<Profesional> findByIdAndNegocio(Long id, Negocio negocio);
}