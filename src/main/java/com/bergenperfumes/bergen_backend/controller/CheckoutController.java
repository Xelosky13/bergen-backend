package com.bergenperfumes.bergen_backend.controller;

import java.util.List;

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
}