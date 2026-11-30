package com.bergenperfumes.bergen_backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bergenperfumes.bergen_backend.model.Region;

public interface RegionRepository extends JpaRepository<Region, Long> {

    // Obtener todas las regiones ordenadas por nombre
    List<Region> findAllByOrderByNombreAsc();

}