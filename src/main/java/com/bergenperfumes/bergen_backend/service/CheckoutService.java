package com.bergenperfumes.bergen_backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.bergenperfumes.bergen_backend.dto.checkout.DireccionDTO;
import com.bergenperfumes.bergen_backend.dto.checkout.CrearDireccionDTO;
import com.bergenperfumes.bergen_backend.repository.DireccionRepository;
import com.bergenperfumes.bergen_backend.repository.UsuarioRepository;
import com.bergenperfumes.bergen_backend.model.Direccion;
import com.bergenperfumes.bergen_backend.model.Usuario;
import com.bergenperfumes.bergen_backend.model.Comuna;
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
    private final DireccionRepository direccionRepository;
    private final UsuarioRepository usuarioRepository;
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

    // Convertir una dirección a DTO
    private DireccionDTO convertirDireccionDTO(Direccion direccion) {
        return new DireccionDTO(
                direccion.getIdDireccion(),
                direccion.getComuna().getRegion().getIdRegion(),
                direccion.getComuna().getRegion().getNombre(),
                direccion.getComuna().getIdComuna(),
                direccion.getComuna().getNombre(),
                direccion.getAlias(),
                direccion.getCalle(),
                direccion.getNumero(),
                direccion.getDepartamento(),
                direccion.getReferencia(),
                direccion.getCodigoPostal());
    }

    // Obtener las direcciones activas del cliente
    @Transactional(readOnly = true)
    public List<DireccionDTO> obtenerDirecciones(Long idUsuario) {
        return direccionRepository
                .findByUsuario_IdUsuarioAndActivaTrueOrderByIdDireccionAsc(idUsuario)
                .stream()
                .map(this::convertirDireccionDTO)
                .toList();
    }

    // Registrar una nueva dirección para el cliente
    @Transactional
    public DireccionDTO crearDireccion(Long idUsuario, CrearDireccionDTO dto) {

        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new NotFoundException("Usuario no encontrado"));

        Comuna comuna = comunaRepository.findById(dto.getIdComuna())
                .orElseThrow(() -> new NotFoundException("Comuna no encontrada"));

        // Asignar los datos de la nueva dirección
        Direccion direccion = new Direccion();

        direccion.setUsuario(usuario);
        direccion.setComuna(comuna);
        direccion.setAlias(dto.getAlias());
        direccion.setCalle(dto.getCalle().trim());
        direccion.setNumero(dto.getNumero().trim());
        direccion.setDepartamento(dto.getDepartamento());
        direccion.setReferencia(dto.getReferencia());
        direccion.setCodigoPostal(dto.getCodigoPostal());
        direccion.setActiva(true);

        // Guardar la dirección y devolver su información
        Direccion direccionGuardada = direccionRepository.save(direccion);

        return convertirDireccionDTO(direccionGuardada);
    }
}