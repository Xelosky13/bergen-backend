package com.bergenperfumes.bergen_backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.bergenperfumes.bergen_backend.repository.MetodoPagoRepository;
import com.bergenperfumes.bergen_backend.repository.MetodoEnvioRepository;
import com.bergenperfumes.bergen_backend.repository.RegionRepository;
import com.bergenperfumes.bergen_backend.repository.ComunaRepository;
import com.bergenperfumes.bergen_backend.repository.DireccionRepository;
import com.bergenperfumes.bergen_backend.repository.UsuarioRepository;
import java.util.List;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import com.bergenperfumes.bergen_backend.model.MetodoPago;
import com.bergenperfumes.bergen_backend.model.MetodoEnvio;
import com.bergenperfumes.bergen_backend.dto.checkout.MetodoPagoDTO;
import com.bergenperfumes.bergen_backend.dto.checkout.MetodoEnvioDTO;
import static org.junit.jupiter.api.Assertions.assertThrows;
import com.bergenperfumes.bergen_backend.model.Region;
import com.bergenperfumes.bergen_backend.model.Comuna;
import com.bergenperfumes.bergen_backend.dto.checkout.RegionDTO;
import com.bergenperfumes.bergen_backend.dto.checkout.ComunaDTO;
import com.bergenperfumes.bergen_backend.exception.NotFoundException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import com.bergenperfumes.bergen_backend.model.Direccion;
import com.bergenperfumes.bergen_backend.model.Usuario;
import com.bergenperfumes.bergen_backend.dto.checkout.DireccionDTO;
import com.bergenperfumes.bergen_backend.dto.checkout.CrearDireccionDTO;

@ExtendWith(MockitoExtension.class)
class CheckoutServiceTest {

    @Mock
    private MetodoPagoRepository metodoPagoRepository;

    @Mock
    private MetodoEnvioRepository metodoEnvioRepository;

    @Mock
    private RegionRepository regionRepository;

    @Mock
    private ComunaRepository comunaRepository;

    @Mock
    private DireccionRepository direccionRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private CheckoutService checkoutService;

    // Verificar la consulta de métodos de pago
    @Test
    void obtenerMetodosPagoCorrectamente() {

        MetodoPago metodo = new MetodoPago();
        metodo.setIdMetodoPago(1L);
        metodo.setNombre("Tarjeta de débito");
        metodo.setDescripcion("Pago con tarjeta");
        metodo.setActivo(true);

        when(metodoPagoRepository.findByActivoTrueOrderByIdMetodoPagoAsc())
                .thenReturn(List.of(metodo));

        List<MetodoPagoDTO> resultado = checkoutService.obtenerMetodosPago();

        assertEquals(1, resultado.size());
        assertEquals(1L, resultado.get(0).getIdMetodoPago());
        assertEquals("Tarjeta de débito", resultado.get(0).getNombre());
        assertEquals("Pago con tarjeta", resultado.get(0).getDescripcion());

        verify(metodoPagoRepository).findByActivoTrueOrderByIdMetodoPagoAsc();
    }

    // Verificar la consulta de métodos de envío
    @Test
    void obtenerMetodosEnvioCorrectamente() {

        MetodoEnvio metodo = new MetodoEnvio();
        metodo.setIdMetodoEnvio(1L);
        metodo.setNombre("Despacho estándar");
        metodo.setDescripcion("Entrega a domicilio");
        metodo.setCosto(new BigDecimal("3990"));
        metodo.setPlazoEstimadoDias(5);
        metodo.setActivo(true);

        when(metodoEnvioRepository.findByActivoTrueOrderByIdMetodoEnvioAsc())
                .thenReturn(List.of(metodo));

        List<MetodoEnvioDTO> resultado = checkoutService.obtenerMetodosEnvio();

        assertEquals(1, resultado.size());
        assertEquals(1L, resultado.get(0).getIdMetodoEnvio());
        assertEquals("Despacho estándar", resultado.get(0).getNombre());
        assertEquals("Entrega a domicilio", resultado.get(0).getDescripcion());
        assertEquals(new BigDecimal("3990"), resultado.get(0).getCosto());
        assertEquals(5, resultado.get(0).getPlazoEstimadoDias());

        verify(metodoEnvioRepository).findByActivoTrueOrderByIdMetodoEnvioAsc();
    }

    // Verificar la consulta de regiones
    @Test
    void obtenerRegionesCorrectamente() {

        Region region = new Region();
        region.setIdRegion(1L);
        region.setNombre("Metropolitana");

        when(regionRepository.findAllByOrderByNombreAsc())
                .thenReturn(List.of(region));

        List<RegionDTO> resultado = checkoutService.obtenerRegiones();

        assertEquals(1, resultado.size());
        assertEquals(1L, resultado.get(0).getIdRegion());
        assertEquals("Metropolitana", resultado.get(0).getNombre());

        verify(regionRepository).findAllByOrderByNombreAsc();
    }

    // Verificar la consulta de comunas de una región
    @Test
    void obtenerComunasCorrectamente() {

        Region region = new Region();
        region.setIdRegion(1L);
        region.setNombre("Metropolitana");

        Comuna comuna = new Comuna();
        comuna.setIdComuna(1L);
        comuna.setNombre("Maipú");
        comuna.setRegion(region);

        when(regionRepository.existsById(1L))
                .thenReturn(true);

        when(comunaRepository.findByRegion_IdRegionOrderByNombreAsc(1L))
                .thenReturn(List.of(comuna));

        List<ComunaDTO> resultado = checkoutService.obtenerComunas(1L);

        assertEquals(1, resultado.size());
        assertEquals(1L, resultado.get(0).getIdComuna());
        assertEquals("Maipú", resultado.get(0).getNombre());
        assertEquals(1L, resultado.get(0).getIdRegion());

        verify(comunaRepository).findByRegion_IdRegionOrderByNombreAsc(1L);
    }

    // Rechazar la consulta de una región inexistente
    @Test
    void obtenerComunasConRegionInexistente() {

        when(regionRepository.existsById(999L))
                .thenReturn(false);

        NotFoundException excepcion = assertThrows(
                NotFoundException.class,
                () -> checkoutService.obtenerComunas(999L));

        assertEquals("Región no encontrada", excepcion.getMessage());
    }
    // Verificar la consulta de direcciones del cliente
    @Test
    void obtenerDireccionesCorrectamente() {

        Region region = new Region();
        region.setIdRegion(1L);
        region.setNombre("Metropolitana");

        Comuna comuna = new Comuna();
        comuna.setIdComuna(1L);
        comuna.setNombre("Maipú");
        comuna.setRegion(region);

        Direccion direccion = new Direccion();
        direccion.setIdDireccion(1L);
        direccion.setComuna(comuna);
        direccion.setCalle("Avenida Central");
        direccion.setNumero("123");
        direccion.setActiva(true);

        when(direccionRepository
                .findByUsuario_IdUsuarioAndActivaTrueOrderByIdDireccionAsc(1L))
                .thenReturn(List.of(direccion));

        List<DireccionDTO> resultado = checkoutService.obtenerDirecciones(1L);

        assertEquals(1, resultado.size());
        assertEquals(1L, resultado.get(0).getIdDireccion());
        assertEquals("Avenida Central", resultado.get(0).getCalle());
        assertEquals("123", resultado.get(0).getNumero());
        assertEquals("Maipú", resultado.get(0).getNombreComuna());

        verify(direccionRepository)
                .findByUsuario_IdUsuarioAndActivaTrueOrderByIdDireccionAsc(1L);
    }

    // Verificar el registro correcto de una dirección
    @Test
    void crearDireccionCorrectamente() {

        Usuario usuario = new Usuario();
        usuario.setIdUsuario(1L);

        Region region = new Region();
        region.setIdRegion(1L);
        region.setNombre("Metropolitana");

        Comuna comuna = new Comuna();
        comuna.setIdComuna(1L);
        comuna.setNombre("Maipú");
        comuna.setRegion(region);

        CrearDireccionDTO dto = new CrearDireccionDTO();
        dto.setIdComuna(1L);
        dto.setAlias("Casa");
        dto.setCalle(" Avenida Central ");
        dto.setNumero("123");

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(usuario));

        when(comunaRepository.findById(1L))
                .thenReturn(Optional.of(comuna));

        when(direccionRepository.save(any(Direccion.class)))
                .thenAnswer(invocacion -> {
                    Direccion direccion = invocacion.getArgument(0);

                    assertSame(usuario, direccion.getUsuario());
                    assertSame(comuna, direccion.getComuna());
                    assertTrue(direccion.getActiva());

                    direccion.setIdDireccion(1L);
                    return direccion;
                });

        DireccionDTO resultado = checkoutService.crearDireccion(1L, dto);

        assertEquals(1L, resultado.getIdDireccion());
        assertEquals("Casa", resultado.getAlias());
        assertEquals("Avenida Central", resultado.getCalle());
        assertEquals("123", resultado.getNumero());
        assertEquals("Maipú", resultado.getNombreComuna());

        verify(direccionRepository).save(any(Direccion.class));
    }

    // Rechazar el registro con una comuna inexistente
    @Test
    void crearDireccionConComunaInexistente() {

        Usuario usuario = new Usuario();
        usuario.setIdUsuario(1L);

        CrearDireccionDTO dto = new CrearDireccionDTO();
        dto.setIdComuna(999L);
        dto.setCalle("Avenida Central");
        dto.setNumero("123");

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(usuario));

        when(comunaRepository.findById(999L))
                .thenReturn(Optional.empty());

        NotFoundException excepcion = assertThrows(
                NotFoundException.class,
                () -> checkoutService.crearDireccion(1L, dto));

        assertEquals("Comuna no encontrada", excepcion.getMessage());

        verify(direccionRepository, never()).save(any(Direccion.class));
    }

    // Rechazar el registro para un usuario inexistente
    @Test
    void crearDireccionConUsuarioInexistente() {

        CrearDireccionDTO dto = new CrearDireccionDTO();
        dto.setIdComuna(1L);
        dto.setCalle("Avenida Central");
        dto.setNumero("123");

        when(usuarioRepository.findById(999L))
                .thenReturn(Optional.empty());

        NotFoundException excepcion = assertThrows(
                NotFoundException.class,
                () -> checkoutService.crearDireccion(999L, dto));

        assertEquals("Usuario no encontrado", excepcion.getMessage());

        verify(direccionRepository, never()).save(any(Direccion.class));
    }
}