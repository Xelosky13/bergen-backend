package com.bergenperfumes.bergen_backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bergenperfumes.bergen_backend.model.MetodoPago;

public interface MetodoPagoRepository extends JpaRepository<MetodoPago, Long> {

    Optional<MetodoPago> findByIdMetodoPagoAndActivoTrue(Long idMetodoPago);

    // Obtener todos los métodos de pago activos
    List<MetodoPago> findByActivoTrueOrderByIdMetodoPagoAsc();

}