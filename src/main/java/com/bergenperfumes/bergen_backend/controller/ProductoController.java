
package com.bergenperfumes.bergen_backend.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.bergenperfumes.bergen_backend.dto.ProductoDTO;
import com.bergenperfumes.bergen_backend.service.ProductoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/v2/productos")
@RequiredArgsConstructor
@Tag(
        name = "Productos",
        description = "Consulta pública del catálogo y administración de productos (solo ADMIN)"
)
public class ProductoController {

    private final ProductoService productoService;

    // GET - Listar productos activos
    @Operation(
            summary = "Listar productos activos",
            description = "Devuelve los productos activos del catálogo. Acceso público."
    )
    @ApiResponse(responseCode = "200", description = "Lista de productos activos")
    @GetMapping
    public ResponseEntity<List<ProductoDTO>> listarProductos() {

        log.info("GET /api/v2/productos");

        return ResponseEntity.ok(
                productoService.listarProductos()
        );
    }

    // GET - Listar productos destacados
    @Operation(
            summary = "Listar productos destacados",
            description = "Devuelve los productos activos marcados como destacados. Acceso público."
    )
    @ApiResponse(responseCode = "200", description = "Lista de productos destacados")
    @GetMapping("/destacados")
    public ResponseEntity<List<ProductoDTO>> listarDestacados() {

        log.info("GET /api/v2/productos/destacados");

        return ResponseEntity.ok(
                productoService.listarDestacados()
        );
    }

    // GET - Filtrar productos por categoría
    @Operation(
            summary = "Filtrar productos por categoría",
            description = "Devuelve los productos activos de una categoría. Acceso público."
    )
    @ApiResponse(responseCode = "200", description = "Productos de la categoría")
    @GetMapping("/categoria/{idCategoria}")
    public ResponseEntity<List<ProductoDTO>> listarPorCategoria(
            @Parameter(description = "ID de la categoría", example = "1")
            @PathVariable Long idCategoria) {

        return ResponseEntity.ok(
                productoService.listarPorCategoria(idCategoria)
        );
    }

    // GET - Filtrar productos por marca
    @Operation(
            summary = "Filtrar productos por marca",
            description = "Devuelve los productos activos de una marca. Acceso público."
    )
    @ApiResponse(responseCode = "200", description = "Productos de la marca")
    @GetMapping("/marca/{idMarca}")
    public ResponseEntity<List<ProductoDTO>> listarPorMarca(
            @Parameter(description = "ID de la marca", example = "3")
            @PathVariable Long idMarca) {

        return ResponseEntity.ok(
                productoService.listarPorMarca(idMarca)
        );
    }

    // GET - Buscar producto por ID
    @Operation(
            summary = "Obtener un producto",
            description = "Devuelve un producto por su ID, incluida su imagen principal. Acceso público."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto encontrado"),
            @ApiResponse(responseCode = "404", description = "El producto no existe")
    })
    @GetMapping("/{id}")
    public ResponseEntity<ProductoDTO> buscarPorId(
            @Parameter(description = "ID del producto", example = "1")
            @PathVariable Long id) {

        return ResponseEntity.ok(
                productoService.buscarPorId(id)
        );
    }

    // POST - Crear producto
    @Operation(
            summary = "Crear un producto",
            description = "Crea un producto nuevo. Requiere sesión con rol ADMIN y token CSRF. "
                    + "La imagen se sube aparte con POST /api/v2/productos/imagenes/upload."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Producto creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "401", description = "Sin sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El usuario no tiene rol ADMIN o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "La marca o la categoría no existen")
    })
    @PostMapping
    public ResponseEntity<ProductoDTO> crearProducto(
        @Valid @RequestBody ProductoDTO dto) {

            log.info("POST /api/v2/productos");

            ProductoDTO creado = productoService.crearProducto(dto);

            return ResponseEntity
                .created(URI.create("/api/v2/productos/" + creado.getIdProducto()))
                .body(creado);
    }

    // PUT - Actualizar producto
    @Operation(
            summary = "Actualizar un producto",
            description = "Reemplaza todos los datos del producto. Requiere sesión con rol ADMIN y token CSRF."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "401", description = "Sin sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El usuario no tiene rol ADMIN o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "El producto, la marca o la categoría no existen")
    })
    @PutMapping("/{id}")
    public ResponseEntity<ProductoDTO> actualizarProducto(
        @Parameter(description = "ID del producto", example = "1")
        @PathVariable Long id,
        @Valid @RequestBody ProductoDTO dto) {

        log.info("PUT /api/v2/productos/{}", id);

        return ResponseEntity.ok(
            productoService.actualizarProducto(id, dto)
        );
    }

    // DELETE - Desactivar producto
    @Operation(
            summary = "Desactivar un producto",
            description = "Eliminación lógica: marca el producto como inactivo y deja de mostrarse en el catálogo. "
                    + "Requiere sesión con rol ADMIN y token CSRF."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Producto desactivado"),
            @ApiResponse(responseCode = "401", description = "Sin sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El usuario no tiene rol ADMIN o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "El producto no existe")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarProducto(
            @Parameter(description = "ID del producto", example = "1")
            @PathVariable Long id) {

        log.info("DELETE /api/v2/productos/{}", id);

        productoService.eliminarProducto(id);

        return ResponseEntity.noContent().build();
    }
}
