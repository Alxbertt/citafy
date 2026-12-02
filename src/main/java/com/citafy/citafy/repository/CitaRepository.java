package com.citafy.citafy.repository;

import com.citafy.citafy.model.Cita;
import com.citafy.citafy.model.Negocio;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CitaRepository extends JpaRepository<Cita, Long> {

    List<Cita> findByClienteUsuarioCorreoOrderByFechaHoraDesc(String correo);

    List<Cita> findByProfesionalId(Long id);

    List<Cita> findByServicioNegocioOrderByFechaHora(Negocio negocio);

    List<Cita> findByServicioNegocioIsNullAndServicioTipoNegocioIdOrderByFechaHora(
            Long tipoId);

    List<Cita> findByServicioNegocioAndFechaHoraGreaterThanEqualAndFechaHoraLessThan(
            Negocio negocio, LocalDateTime inicio, LocalDateTime fin);

    List<Cita> findByServicioNegocioIsNullAndServicioTipoNegocioIdAndFechaHoraGreaterThanEqualAndFechaHoraLessThan(
            Long tipoId, LocalDateTime inicio, LocalDateTime fin);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Cita> findOneByIdAndServicioNegocio(Long id, Negocio negocio);
}