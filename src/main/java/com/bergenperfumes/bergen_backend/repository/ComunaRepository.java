package com.bergenperfumes.bergen_backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bergenperfumes.bergen_backend.model.Comuna;

public interface ComunaRepository extends JpaRepository<Comuna, Long> {

    // Obtener las comunas pertenecientes a una región
    List<Comuna> findByRegion_IdRegionOrderByNombreAsc(Long idRegion);

}