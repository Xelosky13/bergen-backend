
package com.bergenperfumes.bergen_backend.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.bergenperfumes.bergen_backend.dto.ProductoDTO;
import com.bergenperfumes.bergen_backend.service.ProductoService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/productos")
@RequiredArgsConstructor
public class ProductoController {

    private final ProductoService productoService;

    // GET - Listar productos activos
    @GetMapping
    public ResponseEntity<List<ProductoDTO>> listarProductos() {

        log.info("GET /api/productos");

        return ResponseEntity.ok(
                productoService.listarProductos()
        );
    }

    // GET - Listar productos destacados
    @GetMapping("/destacados")
    public ResponseEntity<List<ProductoDTO>> listarDestacados() {

        log.info("GET /api/productos/destacados");

        return ResponseEntity.ok(
                productoService.listarDestacados()
        );
    }

    // GET - Filtrar productos por categoría
    @GetMapping("/categoria/{idCategoria}")
    public ResponseEntity<List<ProductoDTO>> listarPorCategoria(
            @PathVariable Long idCategoria) {

        return ResponseEntity.ok(
                productoService.listarPorCategoria(idCategoria)
        );
    }

    // GET - Filtrar productos por marca
    @GetMapping("/marca/{idMarca}")
    public ResponseEntity<List<ProductoDTO>> listarPorMarca(
            @PathVariable Long idMarca) {

        return ResponseEntity.ok(
                productoService.listarPorMarca(idMarca)
        );
    }

    // GET - Buscar producto por ID
    @GetMapping("/{id}")
    public ResponseEntity<ProductoDTO> buscarPorId(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                productoService.buscarPorId(id)
        );
    }

    // POST - Crear producto
    @PostMapping
    public ResponseEntity<ProductoDTO> crearProducto(
        @Valid @RequestBody ProductoDTO dto) {

            log.info("POST /api/productos");

            ProductoDTO creado = productoService.crearProducto(dto);

            return ResponseEntity
                .created(URI.create("/api/productos/" + creado.getIdProducto()))
                .body(creado);
    }

    // PUT - Actualizar producto
    @PutMapping("/{id}")
    public ResponseEntity<ProductoDTO> actualizarProducto(
        @PathVariable Long id,
        @Valid @RequestBody ProductoDTO dto) {

        log.info("PUT /api/productos/{}", id);

        return ResponseEntity.ok(
            productoService.actualizarProducto(id, dto)
        );
    }

    // DELETE - Desactivar producto
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarProducto(
            @PathVariable Long id) {

        log.info("DELETE /api/productos/{}", id);

        productoService.eliminarProducto(id);

        return ResponseEntity.noContent().build();
    }
}
