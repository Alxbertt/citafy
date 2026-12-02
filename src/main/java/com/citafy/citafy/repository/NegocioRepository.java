package com.citafy.citafy.repository;

import com.citafy.citafy.model.Negocio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NegocioRepository extends JpaRepository<Negocio, Long> {

    Optional<Negocio> findByPropietarioCorreo(String correo);

    Optional<Negocio> findByIdAndPublicadoTrue(Long id);

    @Query("""
        select n from Negocio n
        where n.publicado = true
          and locate(lower(:nombre), lower(n.nombre)) > 0
          and (:tipoId is null or n.tipo.id = :tipoId)
        order by lower(n.nombre), n.id
        """)
    List<Negocio> buscarPublicados(@Param("nombre") String nombre,
                                   @Param("tipoId") Long tipoId);
}