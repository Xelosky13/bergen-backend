
package com.bergenperfumes.bergen_backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import com.bergenperfumes.bergen_backend.model.CarritoItem;

public interface CarritoItemRepository
        extends JpaRepository<CarritoItem, Long> {

    @EntityGraph(attributePaths = {
        "producto",
        "producto.marca"
    })
    List<CarritoItem> findByCarrito_IdCarrito(
        Long idCarrito
    );

    @EntityGraph(attributePaths = {"producto"})
    Optional<CarritoItem>
        findByCarrito_IdCarritoAndProducto_IdProducto(
            Long idCarrito,
            Long idProducto
        );
}
