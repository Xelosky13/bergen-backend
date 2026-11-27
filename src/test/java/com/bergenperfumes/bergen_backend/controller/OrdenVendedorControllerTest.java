package com.bergenperfumes.bergen_backend.controller;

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

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.bergenperfumes.bergen_backend.dto.pedido.PedidoDTO;
import com.bergenperfumes.bergen_backend.exception.GlobalExceptionHandler;
import com.bergenperfumes.bergen_backend.exception.NotFoundException;
import com.bergenperfumes.bergen_backend.service.PedidoService;

@ExtendWith(MockitoExtension.class)
class OrdenVendedorControllerTest {

    @Mock
    private PedidoService pedidoService;

    @InjectMocks
    private OrdenVendedorController ordenVendedorController;

    private MockMvc mockMvc;
    private PedidoDTO pedidoDTO;

    @BeforeEach
    void configurar() {

        mockMvc = MockMvcBuilders
                .standaloneSetup(ordenVendedorController)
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

    // GET  Consultar todos los pedidos
    @Test
    void obtenerPedidos_debeRetornar200() throws Exception {

        PedidoDTO segundoPedido = new PedidoDTO();
        segundoPedido.setIdPedido(101L);
        segundoPedido.setIdUsuario(2L);
        segundoPedido.setEstado("PENDIENTE_PAGO");

        when(pedidoService.obtenerPedidosVendedor())
                .thenReturn(List.of(pedidoDTO, segundoPedido));

        mockMvc.perform(get("/api/v2/vendedor/pedidos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].idPedido").value(100))
                .andExpect(jsonPath("$[0].idUsuario").value(1))
                .andExpect(jsonPath("$[1].idPedido").value(101))
                .andExpect(jsonPath("$[1].idUsuario").value(2));

        verify(pedidoService).obtenerPedidosVendedor();
    }

    // GET - Consultar pedidos cuando no existen registros
    @Test
    void obtenerPedidosSinRegistros_debeRetornar200() throws Exception {

        when(pedidoService.obtenerPedidosVendedor())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v2/vendedor/pedidos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(pedidoService).obtenerPedidosVendedor();
    }

    // GET - Consultar un pedido específico
    @Test
    void obtenerPedido_debeRetornar200() throws Exception {

        when(pedidoService.obtenerPedidoVendedor(100L))
                .thenReturn(pedidoDTO);

        mockMvc.perform(get("/api/v2/vendedor/pedidos/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idPedido").value(100))
                .andExpect(jsonPath("$.idUsuario").value(1))
                .andExpect(jsonPath("$.estado").value("PENDIENTE_PAGO"))
                .andExpect(jsonPath("$.metodoPago").value("Transferencia"))
                .andExpect(jsonPath("$.metodoEnvio").value("Despacho a domicilio"))
                .andExpect(jsonPath("$.total").value(103970));

        verify(pedidoService).obtenerPedidoVendedor(100L);
    }

    // GET - Consultar un pedido inexistente
    @Test
    void obtenerPedidoInexistente_debeRetornar404() throws Exception {

        when(pedidoService.obtenerPedidoVendedor(999L))
                .thenThrow(new NotFoundException("Pedido no encontrado"));

        mockMvc.perform(get("/api/v2/vendedor/pedidos/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensaje")
                        .value("Pedido no encontrado"));

        verify(pedidoService).obtenerPedidoVendedor(999L);
    }
}