
package com.bergenperfumes.bergen_backend.controller;

import com.bergenperfumes.bergen_backend.dto.CarritoCantidadDTO;
import com.bergenperfumes.bergen_backend.dto.CarritoDTO;
import com.bergenperfumes.bergen_backend.security.ServicioUsuarioAutenticado;
import com.bergenperfumes.bergen_backend.service.CarritoService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/v2/carrito")
@RequiredArgsConstructor
public class CarritoController {

    private final CarritoService carritoService;
    private final ServicioUsuarioAutenticado servicioUsuarioAutenticado;

    // Consultar carrito del usuario autenticado
    @GetMapping
    public ResponseEntity<CarritoDTO> obtenerCarrito() {

        Long idUsuario =
                servicioUsuarioAutenticado.obtenerIdUsuario();

        CarritoDTO carrito =
                carritoService.obtenerCarrito(idUsuario);

        return ResponseEntity.ok(carrito);
    }

    // Agregar un producto al carrito
        @PostMapping("/productos/{idProducto}")
        public ResponseEntity<CarritoDTO> agregarProducto(
                @PathVariable Long idProducto,
                @Valid @RequestBody CarritoCantidadDTO dto,
                @RequestHeader(
                        value = "X-Usuario-Esperado",
                        required = false
                ) Long idUsuarioEsperado
        ) {

        Long idUsuario =
                servicioUsuarioAutenticado.obtenerIdUsuario();

        if (
                idUsuarioEsperado != null &&
                !idUsuario.equals(idUsuarioEsperado)
        ) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "La sesión del cliente ha cambiado."
                );
        }

        CarritoDTO carrito = carritoService.agregarProducto(
                idUsuario,
                idProducto,
                dto.getCantidad()
        );

        return ResponseEntity.ok(carrito);
        }

    // Modificar la cantidad de un producto
    @PutMapping("/productos/{idProducto}")
    public ResponseEntity<CarritoDTO> cambiarCantidad(
            @PathVariable Long idProducto,
            @Valid @RequestBody CarritoCantidadDTO dto
    ) {

        Long idUsuario =
                servicioUsuarioAutenticado.obtenerIdUsuario();

        CarritoDTO carrito = carritoService.cambiarCantidad(
                idUsuario,
                idProducto,
                dto.getCantidad()
        );

        return ResponseEntity.ok(carrito);
    }

    // Eliminar un producto del carrito
    @DeleteMapping("/productos/{idProducto}")
    public ResponseEntity<CarritoDTO> eliminarProducto(
            @PathVariable Long idProducto
    ) {

        Long idUsuario =
                servicioUsuarioAutenticado.obtenerIdUsuario();

        CarritoDTO carrito = carritoService.eliminarProducto(
                idUsuario,
                idProducto
        );

        return ResponseEntity.ok(carrito);
    }

    // Vaciar el carrito
    @DeleteMapping
    public ResponseEntity<CarritoDTO> vaciarCarrito() {

        Long idUsuario =
                servicioUsuarioAutenticado.obtenerIdUsuario();

        CarritoDTO carrito =
                carritoService.vaciarCarrito(idUsuario);

        return ResponseEntity.ok(carrito);
    }
}
