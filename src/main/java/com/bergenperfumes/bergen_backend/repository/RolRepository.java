
package com.bergenperfumes.bergen_backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bergenperfumes.bergen_backend.model.Rol;

public interface RolRepository
        extends JpaRepository<Rol, Long> {

    Optional<Rol> findByNombre(String nombre);
}
