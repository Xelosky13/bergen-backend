
package com.bergenperfumes.bergen_backend.repository;

import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bergenperfumes.bergen_backend.model.Imagen;

public interface ImagenRepository extends JpaRepository<Imagen, Long> {

    // Buscar la imagen principal de un producto
    Optional<Imagen> findFirstByProducto_IdProductoAndPrincipalTrueOrderByOrdenAsc(
            Long idProducto
    );

    // Listar todas las imágenes de un producto ordenadas
    List<Imagen> findByProducto_IdProductoOrderByOrdenAsc(
            Long idProducto
    );


    List<Imagen> findByPrincipalTrueAndProducto_IdProductoIn(
            List<Long> idsProductos
    );

}
