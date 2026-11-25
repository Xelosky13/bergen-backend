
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

import com.bergenperfumes.bergen_backend.dto.ProductoDTO;
import com.bergenperfumes.bergen_backend.exception.GlobalExceptionHandler;
import com.bergenperfumes.bergen_backend.exception.NotFoundException;
import com.bergenperfumes.bergen_backend.service.ProductoService;

@ExtendWith(MockitoExtension.class)
class ProductoControllerTest {

    @Mock
    private ProductoService productoService;

    @InjectMocks
    private ProductoController productoController;

    private MockMvc mockMvc;
    private ProductoDTO productoDTO;

    @BeforeEach
    void configurar() {

        mockMvc = MockMvcBuilders
                .standaloneSetup(productoController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        productoDTO = new ProductoDTO();

        productoDTO.setIdProducto(1L);
        productoDTO.setIdCategoria(1L);
        productoDTO.setNombreCategoria("Masculino");
        productoDTO.setIdMarca(3L);
        productoDTO.setNombreMarca("Ralph Lauren");
        productoDTO.setNombre("Polo Blue");
        productoDTO.setPrecio(new BigDecimal("64000"));
        productoDTO.setStock(15);
        productoDTO.setActivo(true);
        productoDTO.setDestacado(false);
    }

    // GET - Listar productos
    @Test
    void listarProductos_debeRetornar200() throws Exception {

        when(productoService.listarProductos())
                .thenReturn(List.of(productoDTO));

        mockMvc.perform(get("/api/v2/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Polo Blue"))
                .andExpect(jsonPath("$[0].precio").value(64000));

        verify(productoService).listarProductos();
    }

    // GET - Buscar producto existente
    @Test
    void buscarPorId_debeRetornar200() throws Exception {

        when(productoService.buscarPorId(1L))
                .thenReturn(productoDTO);

        mockMvc.perform(get("/api/v2/productos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idProducto").value(1))
                .andExpect(jsonPath("$.nombre").value("Polo Blue"));

        verify(productoService).buscarPorId(1L);
    }

    // GET - Producto inexistente
    @Test
    void buscarPorId_debeRetornar404() throws Exception {

        when(productoService.buscarPorId(999L))
                .thenThrow(
                        new NotFoundException("Producto no encontrado: 999")
                );

        mockMvc.perform(get("/api/v2/productos/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensaje")
                        .value("Producto no encontrado: 999"));
    }

    // POST - Crear producto
    @Test
    void crearProducto_debeRetornar201() throws Exception {

        when(productoService.crearProducto(any(ProductoDTO.class)))
                .thenReturn(productoDTO);

        String json = """
                {
                    "idCategoria": 1,
                    "idMarca": 3,
                    "nombre": "Polo Blue",
                    "precio": 64000,
                    "stock": 15
                }
                """;

        mockMvc.perform(post("/api/v2/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location", "/api/v2/productos/1"))
                .andExpect(jsonPath("$.nombre").value("Polo Blue"));

        verify(productoService).crearProducto(any(ProductoDTO.class));
    }

    // POST - Producto inválido
    @Test
    void crearProducto_debeRetornar400() throws Exception {

        String json = """
                {
                    "idCategoria": 1,
                    "idMarca": 3,
                    "nombre": "",
                    "precio": -1000,
                    "stock": -5
                }
                """;

        mockMvc.perform(post("/api/v2/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verify(productoService, never())
                .crearProducto(any(ProductoDTO.class));
    }

    // PUT - Actualizar producto
    @Test
    void actualizarProducto_debeRetornar200() throws Exception {

        when(productoService.actualizarProducto(
                eq(1L), any(ProductoDTO.class)))
                .thenReturn(productoDTO);

        String json = """
                {
                    "idCategoria": 1,
                    "idMarca": 3,
                    "nombre": "Polo Blue",
                    "precio": 64000,
                    "stock": 15
                }
                """;

        mockMvc.perform(put("/api/v2/productos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Polo Blue"));

        verify(productoService).actualizarProducto(
                eq(1L), any(ProductoDTO.class));
    }

    // DELETE - Desactivar producto
    @Test
    void eliminarProducto_debeRetornar204() throws Exception {

        mockMvc.perform(delete("/api/v2/productos/1"))
                .andExpect(status().isNoContent());

        verify(productoService).eliminarProducto(1L);
    }
}
