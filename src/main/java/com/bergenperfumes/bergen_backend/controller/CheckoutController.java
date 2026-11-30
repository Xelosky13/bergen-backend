package com.bergenperfumes.bergen_backend.controller;

import java.util.List;
import com.bergenperfumes.bergen_backend.security.ServicioUsuarioAutenticado;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;
import com.bergenperfumes.bergen_backend.dto.checkout.DireccionDTO;
import com.bergenperfumes.bergen_backend.dto.checkout.CrearDireccionDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import com.bergenperfumes.bergen_backend.dto.checkout.RegionDTO;
import com.bergenperfumes.bergen_backend.dto.checkout.ComunaDTO;
import com.bergenperfumes.bergen_backend.dto.checkout.MetodoPagoDTO;
import com.bergenperfumes.bergen_backend.dto.checkout.MetodoEnvioDTO;
import com.bergenperfumes.bergen_backend.service.CheckoutService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v2")
@RequiredArgsConstructor
public class CheckoutController {

    private final CheckoutService checkoutService;
    private final ServicioUsuarioAutenticado servicioUsuarioAutenticado;

    // Consultar los métodos de pago disponibles
    @GetMapping("/metodos-pago")
    public ResponseEntity<List<MetodoPagoDTO>> obtenerMetodosPago() {
        return ResponseEntity.ok(checkoutService.obtenerMetodosPago());
    }

    // Consultar los métodos de envío disponibles
    @GetMapping("/metodos-envio")
    public ResponseEntity<List<MetodoEnvioDTO>> obtenerMetodosEnvio() {
        return ResponseEntity.ok(checkoutService.obtenerMetodosEnvio());
    }

    // Consultar todas las regiones disponibles
    @GetMapping("/regiones")
    public ResponseEntity<List<RegionDTO>> obtenerRegiones() {
        return ResponseEntity.ok(checkoutService.obtenerRegiones());
    }

    // Consultar las comunas de una región
    @GetMapping("/regiones/{idRegion}/comunas")
    public ResponseEntity<List<ComunaDTO>> obtenerComunas(@PathVariable Long idRegion) {
        return ResponseEntity.ok(checkoutService.obtenerComunas(idRegion));
    }

    // Consultar las direcciones del cliente autenticado
    @GetMapping("/direcciones")
    public ResponseEntity<List<DireccionDTO>> obtenerDirecciones() {

        Long idUsuario = servicioUsuarioAutenticado.obtenerIdUsuario();

        List<DireccionDTO> direcciones =
                checkoutService.obtenerDirecciones(idUsuario);

        return ResponseEntity.ok(direcciones);
    }

    // Registrar una dirección para el cliente autenticado
    @PostMapping("/direcciones")
    public ResponseEntity<DireccionDTO> crearDireccion(
            @Valid @RequestBody CrearDireccionDTO dto
    ) {

        Long idUsuario = servicioUsuarioAutenticado.obtenerIdUsuario();

        DireccionDTO direccion =
                checkoutService.crearDireccion(idUsuario, dto);

        return ResponseEntity.status(HttpStatus.CREATED).body(direccion);
    }
}