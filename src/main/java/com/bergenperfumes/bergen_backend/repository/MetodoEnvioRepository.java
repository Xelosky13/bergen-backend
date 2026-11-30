package com.bergenperfumes.bergen_backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bergenperfumes.bergen_backend.model.MetodoEnvio;

public interface MetodoEnvioRepository extends JpaRepository<MetodoEnvio, Long> {

    Optional<MetodoEnvio> findByIdMetodoEnvioAndActivoTrue(Long idMetodoEnvio);

    // Obtener todos los métodos de envío activos
    List<MetodoEnvio> findByActivoTrueOrderByIdMetodoEnvioAsc();

}