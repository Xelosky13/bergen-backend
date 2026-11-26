package com.bergenperfumes.bergen_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bergenperfumes.bergen_backend.model.MetodoPago;

public interface MetodoPagoRepository extends JpaRepository<MetodoPago, Long> {
    
}