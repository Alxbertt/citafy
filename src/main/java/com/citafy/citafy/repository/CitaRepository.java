package com.citafy.citafy.repository;

import com.citafy.citafy.model.Cita;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface CitaRepository extends JpaRepository<Cita, Long> {

    List<Cita> findByServicio_TipoNegocio_IdAndFechaHoraGreaterThanEqualAndFechaHoraLessThan(
            Long negocioId,
            LocalDateTime inicio,
            LocalDateTime fin);
}