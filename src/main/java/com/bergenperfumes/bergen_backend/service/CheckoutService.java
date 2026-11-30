package com.bergenperfumes.bergen_backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bergenperfumes.bergen_backend.dto.checkout.MetodoPagoDTO;
import com.bergenperfumes.bergen_backend.dto.checkout.MetodoEnvioDTO;
import com.bergenperfumes.bergen_backend.repository.MetodoPagoRepository;
import com.bergenperfumes.bergen_backend.repository.MetodoEnvioRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CheckoutService {

    private final MetodoPagoRepository metodoPagoRepository;
    private final MetodoEnvioRepository metodoEnvioRepository;

    // Obtener los métodos de pago disponibles
    @Transactional(readOnly = true)
    public List<MetodoPagoDTO> obtenerMetodosPago() {
        return metodoPagoRepository.findByActivoTrueOrderByIdMetodoPagoAsc()
                .stream()
                .map(metodo -> new MetodoPagoDTO(
                        metodo.getIdMetodoPago(),
                        metodo.getNombre(),
                        metodo.getDescripcion()))
                .toList();
    }

    // Obtener los métodos de envío disponibles
    @Transactional(readOnly = true)
    public List<MetodoEnvioDTO> obtenerMetodosEnvio() {
        return metodoEnvioRepository.findByActivoTrueOrderByIdMetodoEnvioAsc()
                .stream()
                .map(metodo -> new MetodoEnvioDTO(
                        metodo.getIdMetodoEnvio(),
                        metodo.getNombre(),
                        metodo.getDescripcion(),
                        metodo.getCosto(),
                        metodo.getPlazoEstimadoDias()))
                .toList();
    }

}