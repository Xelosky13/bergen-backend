package com.bergenperfumes.bergen_backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bergenperfumes.bergen_backend.dto.checkout.MetodoPagoDTO;
import com.bergenperfumes.bergen_backend.dto.checkout.MetodoEnvioDTO;
import com.bergenperfumes.bergen_backend.repository.MetodoPagoRepository;
import com.bergenperfumes.bergen_backend.repository.MetodoEnvioRepository;
import com.bergenperfumes.bergen_backend.dto.checkout.RegionDTO;
import com.bergenperfumes.bergen_backend.dto.checkout.ComunaDTO;
import com.bergenperfumes.bergen_backend.repository.RegionRepository;
import com.bergenperfumes.bergen_backend.repository.ComunaRepository;
import com.bergenperfumes.bergen_backend.exception.NotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CheckoutService {

    private final MetodoPagoRepository metodoPagoRepository;
    private final MetodoEnvioRepository metodoEnvioRepository;
    private final RegionRepository regionRepository;
    private final ComunaRepository comunaRepository;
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
    // Obtener todas las regiones disponibles
    @Transactional(readOnly = true)
    public List<RegionDTO> obtenerRegiones() {
        return regionRepository.findAllByOrderByNombreAsc()
                .stream()
                .map(region -> new RegionDTO(
                        region.getIdRegion(),
                        region.getNombre()))
                .toList();
    }
    // Obtener las comunas de una región
    @Transactional(readOnly = true)
    public List<ComunaDTO> obtenerComunas(Long idRegion) {

        if (!regionRepository.existsById(idRegion)) {
            throw new NotFoundException("Región no encontrada");
        }

        return comunaRepository.findByRegion_IdRegionOrderByNombreAsc(idRegion)
                .stream()
                .map(comuna -> new ComunaDTO(
                        comuna.getIdComuna(),
                        comuna.getNombre(),
                        comuna.getRegion().getIdRegion()))
                .toList();
    }
}