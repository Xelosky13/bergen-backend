package com.bergenperfumes.bergen_backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bergenperfumes.bergen_backend.model.Direccion;

public interface DireccionRepository extends JpaRepository<Direccion, Long> {

    Optional<Direccion> findByIdDireccionAndUsuario_IdUsuarioAndActivaTrue(Long idDireccion, Long idUsuario);

    // Obtener las direcciones activas del cliente
    List<Direccion> findByUsuario_IdUsuarioAndActivaTrueOrderByIdDireccionAsc(Long idUsuario);

}