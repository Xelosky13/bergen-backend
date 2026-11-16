
package com.bergenperfumes.bergen_backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bergenperfumes.bergen_backend.model.Carrito;

public interface CarritoRepository extends JpaRepository<Carrito, Long> {

    Optional<Carrito> findByUsuario_IdUsuario(Long idUsuario);
}
