package com.bergenperfumes.bergen_backend.repository;

import java.util.List;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.EntityGraph;

import com.bergenperfumes.bergen_backend.model.Producto;

@Repository
public interface ProductoRepository extends JpaRepository <Producto, Long> {
    @EntityGraph(attributePaths = {"categoria", "marca"})
    List<Producto> findByActivoTrue();

    List<Producto> findByDestacadoTrueAndActivoTrue();

    List<Producto> findByCategoria_IdCategoriaAndActivoTrue(Long idCategoria);

    List<Producto> findByMarca_IdMarcaAndActivoTrue(Long idMarca);

    boolean existsByNombreIgnoreCase(String nombre);
    
}
