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

import com.bergenperfumes.bergen_backend.dto.pedido.CrearPedidoDTO;
import com.bergenperfumes.bergen_backend.dto.pedido.PedidoDTO;
import com.bergenperfumes.bergen_backend.exception.GlobalExceptionHandler;
import com.bergenperfumes.bergen_backend.exception.NotFoundException;
import com.bergenperfumes.bergen_backend.security.ServicioUsuarioAutenticado;
import com.bergenperfumes.bergen_backend.service.PedidoService;

@ExtendWith(MockitoExtension.class)
class PedidoControllerTest {

    @Mock
    private PedidoService pedidoService;

    @Mock
    private ServicioUsuarioAutenticado servicioUsuarioAutenticado;

    @InjectMocks
    private PedidoController pedidoController;

    private MockMvc mockMvc;
    private PedidoDTO pedidoDTO;

    @BeforeEach
    void configurar() {

        mockMvc = MockMvcBuilders
                .standaloneSetup(pedidoController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        pedidoDTO = new PedidoDTO();

        pedidoDTO.setIdPedido(100L);
        pedidoDTO.setIdUsuario(1L);
        pedidoDTO.setEstado("PENDIENTE_PAGO");
        pedidoDTO.setIdDireccion(1L);
        pedidoDTO.setMetodoPago("Transferencia");
        pedidoDTO.setMetodoEnvio("Despacho a domicilio");
        pedidoDTO.setSubtotal(new BigDecimal("99980"));
        pedidoDTO.setCostoEnvio(new BigDecimal("3990"));
        pedidoDTO.setTotal(new BigDecimal("103970"));
        pedidoDTO.setDetalles(List.of());
    }

    // POST  Crear pedido correctamente
    @Test
    void crearPedido_debeRetornar201() throws Exception {

        when(servicioUsuarioAutenticado.obtenerIdUsuario())
                .thenReturn(1L);

        when(pedidoService.crearPedido(eq(1L), any(CrearPedidoDTO.class)))
                .thenReturn(pedidoDTO);

        String json = """
                {
                    "idDireccion": 1,
                    "idMetodoPago": 1,
                    "idMetodoEnvio": 1
                }
                """;

        mockMvc.perform(post("/api/v2/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idPedido").value(100))
                .andExpect(jsonPath("$.idUsuario").value(1))
                .andExpect(jsonPath("$.estado").value("PENDIENTE_PAGO"))
                .andExpect(jsonPath("$.subtotal").value(99980))
                .andExpect(jsonPath("$.costoEnvio").value(3990))
                .andExpect(jsonPath("$.total").value(103970));

        verify(servicioUsuarioAutenticado).obtenerIdUsuario();

        verify(pedidoService).crearPedido(
                eq(1L), any(CrearPedidoDTO.class));
    }

    // POST  Crear pedido con datos inválidos
    @Test
    void crearPedidoConDatosInvalidos_debeRetornar400() throws Exception {

        String json = """
                {
                    "idDireccion": -1,
                    "idMetodoPago": 0,
                    "idMetodoEnvio": 0
                }
                """;

        mockMvc.perform(post("/api/v2/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(servicioUsuarioAutenticado);
        verifyNoInteractions(pedidoService);
    }

    // POST  Crear pedido con stock insuficiente
    @Test
    void crearPedidoConStockInsuficiente_debeRetornar400() throws Exception {

        when(servicioUsuarioAutenticado.obtenerIdUsuario())
                .thenReturn(1L);

        when(pedidoService.crearPedido(eq(1L), any(CrearPedidoDTO.class)))
                .thenThrow(new IllegalArgumentException(
                        "Stock insuficiente para el producto Perfume de prueba"));

        String json = """
                {
                    "idDireccion": 1,
                    "idMetodoPago": 1,
                    "idMetodoEnvio": 1
                }
                """;

        mockMvc.perform(post("/api/v2/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.mensaje")
                        .value("Stock insuficiente para el producto Perfume de prueba"));

        verify(servicioUsuarioAutenticado).obtenerIdUsuario();

        verify(pedidoService).crearPedido(
                eq(1L), any(CrearPedidoDTO.class));
    }

    // GET  Consultar historial de pedidos del usuario
    @Test
    void obtenerPedidos_debeRetornar200() throws Exception {

        when(servicioUsuarioAutenticado.obtenerIdUsuario())
                .thenReturn(1L);

        when(pedidoService.obtenerPedidosUsuario(1L))
                .thenReturn(List.of(pedidoDTO));

        mockMvc.perform(get("/api/v2/pedidos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idPedido").value(100))
                .andExpect(jsonPath("$[0].idUsuario").value(1))
                .andExpect(jsonPath("$[0].estado").value("PENDIENTE_PAGO"))
                .andExpect(jsonPath("$[0].total").value(103970));

        verify(servicioUsuarioAutenticado).obtenerIdUsuario();
        verify(pedidoService).obtenerPedidosUsuario(1L);
    }

    // GET  Consultar un pedido propio
    @Test
    void obtenerPedido_debeRetornar200() throws Exception {

        when(servicioUsuarioAutenticado.obtenerIdUsuario())
                .thenReturn(1L);

        when(pedidoService.obtenerPedidoUsuario(100L, 1L))
                .thenReturn(pedidoDTO);

        mockMvc.perform(get("/api/v2/pedidos/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idPedido").value(100))
                .andExpect(jsonPath("$.idUsuario").value(1))
                .andExpect(jsonPath("$.estado").value("PENDIENTE_PAGO"))
                .andExpect(jsonPath("$.metodoPago").value("Transferencia"))
                .andExpect(jsonPath("$.metodoEnvio").value("Despacho a domicilio"))
                .andExpect(jsonPath("$.total").value(103970));

        verify(servicioUsuarioAutenticado).obtenerIdUsuario();
        verify(pedidoService).obtenerPedidoUsuario(100L, 1L);
    }

    // GET - Consultar un pedido ajeno o inexistente
    @Test
    void obtenerPedidoAjeno_debeRetornar404() throws Exception {

        when(servicioUsuarioAutenticado.obtenerIdUsuario())
                .thenReturn(2L);

        when(pedidoService.obtenerPedidoUsuario(100L, 2L))
                .thenThrow(new NotFoundException("Pedido no encontrado"));

        mockMvc.perform(get("/api/v2/pedidos/100"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensaje")
                        .value("Pedido no encontrado"));

        verify(servicioUsuarioAutenticado).obtenerIdUsuario();
        verify(pedidoService).obtenerPedidoUsuario(100L, 2L);
    }
}