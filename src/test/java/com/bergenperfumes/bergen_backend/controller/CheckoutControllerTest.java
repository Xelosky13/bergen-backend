package com.bergenperfumes.bergen_backend.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.bergenperfumes.bergen_backend.dto.checkout.MetodoPagoDTO;
import com.bergenperfumes.bergen_backend.dto.checkout.MetodoEnvioDTO;
import com.bergenperfumes.bergen_backend.dto.checkout.RegionDTO;
import com.bergenperfumes.bergen_backend.dto.checkout.ComunaDTO;
import com.bergenperfumes.bergen_backend.dto.checkout.DireccionDTO;
import com.bergenperfumes.bergen_backend.dto.checkout.CrearDireccionDTO;
import com.bergenperfumes.bergen_backend.exception.GlobalExceptionHandler;
import com.bergenperfumes.bergen_backend.exception.NotFoundException;
import com.bergenperfumes.bergen_backend.security.ServicioUsuarioAutenticado;
import com.bergenperfumes.bergen_backend.service.CheckoutService;

@ExtendWith(MockitoExtension.class)
class CheckoutControllerTest {

    @Mock
    private CheckoutService checkoutService;

    @Mock
    private ServicioUsuarioAutenticado servicioUsuarioAutenticado;

    @InjectMocks
    private CheckoutController checkoutController;

    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {

        mockMvc = MockMvcBuilders
                .standaloneSetup(checkoutController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // GET - Consultar los métodos de pago disponibles
    @Test
    void obtenerMetodosPago_debeRetornar200() throws Exception {

        MetodoPagoDTO metodo = new MetodoPagoDTO(
                1L,
                "Tarjeta de débito",
                "Pago con tarjeta");

        when(checkoutService.obtenerMetodosPago())
                .thenReturn(List.of(metodo));

        mockMvc.perform(get("/api/v2/metodos-pago"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idMetodoPago").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Tarjeta de débito"))
                .andExpect(jsonPath("$[0].descripcion").value("Pago con tarjeta"));

        verify(checkoutService).obtenerMetodosPago();
    }

    // GET - Consultar los métodos de envío disponibles
    @Test
    void obtenerMetodosEnvio_debeRetornar200() throws Exception {

        MetodoEnvioDTO metodo = new MetodoEnvioDTO(
                1L,
                "Despacho estándar",
                "Entrega a domicilio",
                new BigDecimal("3990"),
                5);

        when(checkoutService.obtenerMetodosEnvio())
                .thenReturn(List.of(metodo));

        mockMvc.perform(get("/api/v2/metodos-envio"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idMetodoEnvio").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Despacho estándar"))
                .andExpect(jsonPath("$[0].descripcion").value("Entrega a domicilio"))
                .andExpect(jsonPath("$[0].costo").value(3990))
                .andExpect(jsonPath("$[0].plazoEstimadoDias").value(5));

        verify(checkoutService).obtenerMetodosEnvio();
    }

    // GET - Consultar las regiones disponibles
    @Test
    void obtenerRegiones_debeRetornar200() throws Exception {

        RegionDTO region = new RegionDTO(
                1L,
                "Metropolitana");

        when(checkoutService.obtenerRegiones())
                .thenReturn(List.of(region));

        mockMvc.perform(get("/api/v2/regiones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idRegion").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Metropolitana"));

        verify(checkoutService).obtenerRegiones();
    }

    // GET - Consultar las comunas de una región
    @Test
    void obtenerComunas_debeRetornar200() throws Exception {

        ComunaDTO comuna = new ComunaDTO(
                1L,
                "Maipú",
                1L);

        when(checkoutService.obtenerComunas(1L))
                .thenReturn(List.of(comuna));

        mockMvc.perform(get("/api/v2/regiones/1/comunas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idComuna").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Maipú"))
                .andExpect(jsonPath("$[0].idRegion").value(1));

        verify(checkoutService).obtenerComunas(1L);
    }

    // GET - Consultar comunas de una región inexistente
    @Test
    void obtenerComunasConRegionInexistente_debeRetornar404() throws Exception {

        when(checkoutService.obtenerComunas(999L))
                .thenThrow(new NotFoundException("Región no encontrada"));

        mockMvc.perform(get("/api/v2/regiones/999/comunas"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensaje").value("Región no encontrada"));

        verify(checkoutService).obtenerComunas(999L);
    }

    // GET - Consultar las direcciones del cliente autenticado
    @Test
    void obtenerDirecciones_debeRetornar200() throws Exception {

        DireccionDTO direccion = new DireccionDTO();
        direccion.setIdDireccion(1L);
        direccion.setCalle("Avenida Central");
        direccion.setNumero("123");
        direccion.setNombreComuna("Maipú");

        when(servicioUsuarioAutenticado.obtenerIdUsuario())
                .thenReturn(1L);

        when(checkoutService.obtenerDirecciones(1L))
                .thenReturn(List.of(direccion));

        mockMvc.perform(get("/api/v2/direcciones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idDireccion").value(1))
                .andExpect(jsonPath("$[0].calle").value("Avenida Central"))
                .andExpect(jsonPath("$[0].numero").value("123"))
                .andExpect(jsonPath("$[0].nombreComuna").value("Maipú"));

        verify(servicioUsuarioAutenticado).obtenerIdUsuario();
        verify(checkoutService).obtenerDirecciones(1L);
    }

    // POST - Registrar una dirección correctamente
    @Test
    void crearDireccion_debeRetornar201() throws Exception {

        DireccionDTO direccion = new DireccionDTO();
        direccion.setIdDireccion(1L);
        direccion.setIdComuna(1L);
        direccion.setAlias("Casa");
        direccion.setCalle("Avenida Central");
        direccion.setNumero("123");

        when(servicioUsuarioAutenticado.obtenerIdUsuario())
                .thenReturn(1L);

        when(checkoutService.crearDireccion(eq(1L), any(CrearDireccionDTO.class)))
                .thenReturn(direccion);

        String json = """
                {
                    "idComuna": 1,
                    "alias": "Casa",
                    "calle": "Avenida Central",
                    "numero": "123"
                }
                """;

        mockMvc.perform(post("/api/v2/direcciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idDireccion").value(1))
                .andExpect(jsonPath("$.idComuna").value(1))
                .andExpect(jsonPath("$.alias").value("Casa"))
                .andExpect(jsonPath("$.calle").value("Avenida Central"))
                .andExpect(jsonPath("$.numero").value("123"));

        verify(servicioUsuarioAutenticado).obtenerIdUsuario();

        verify(checkoutService).crearDireccion(
                eq(1L), any(CrearDireccionDTO.class));
    }

    // POST - Rechazar una dirección con datos inválidos
    @Test
    void crearDireccionConDatosInvalidos_debeRetornar400() throws Exception {

        String json = """
                {
                    "idComuna": 0,
                    "calle": "",
                    "numero": ""
                }
                """;

        mockMvc.perform(post("/api/v2/direcciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(servicioUsuarioAutenticado);
        verifyNoInteractions(checkoutService);
    }
}