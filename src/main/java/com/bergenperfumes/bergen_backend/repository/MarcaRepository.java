
package com.bergenperfumes.bergen_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.bergenperfumes.bergen_backend.model.Marca;

@Repository
public interface MarcaRepository extends JpaRepository<Marca, Long> {
}
