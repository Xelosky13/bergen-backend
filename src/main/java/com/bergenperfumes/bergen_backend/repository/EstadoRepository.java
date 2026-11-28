package com.bergenperfumes.bergen_backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bergenperfumes.bergen_backend.model.Estado;

public interface EstadoRepository extends JpaRepository<Estado, Long> {

    Optional<Estado> findByNombreIgnoreCase(String nombre);

}