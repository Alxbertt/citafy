package com.citafy.citafy.repository;

import com.citafy.citafy.model.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    List<Cliente> findByUsuarioIsNull();

    Optional<Cliente> findByIdAndUsuarioIsNull(Long id);

    Optional<Cliente> findByUsuarioCorreo(String correo);
}