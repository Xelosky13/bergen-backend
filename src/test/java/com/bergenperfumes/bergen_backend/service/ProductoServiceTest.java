package com.bergenperfumes.bergen_backend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.bergenperfumes.bergen_backend.dto.ProductoDTO;
import com.bergenperfumes.bergen_backend.exception.NotFoundException;
import com.bergenperfumes.bergen_backend.model.Categoria;
import com.bergenperfumes.bergen_backend.model.Marca;
import com.bergenperfumes.bergen_backend.model.Producto;
import com.bergenperfumes.bergen_backend.repository.CategoriaRepository;
import com.bergenperfumes.bergen_backend.repository.MarcaRepository;
import com.bergenperfumes.bergen_backend.repository.ProductoRepository;
import com.bergenperfumes.bergen_backend.repository.ImagenRepository;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

        @Mock
        private ProductoRepository productoRepository;

        @Mock
        private CategoriaRepository categoriaRepository;

        @Mock
        private MarcaRepository marcaRepository;
        
        @Mock
        private ImagenRepository imagenRepository;

        @InjectMocks
        private ProductoService productoService;

        private Producto producto;

        @BeforeEach
        void configurar() {

                Categoria categoria = new Categoria();
                categoria.setIdCategoria(1L);
                categoria.setNombre("Masculino");

                Marca marca = new Marca();
                marca.setIdMarca(3L);
                marca.setNombre("Ralph Lauren");

                producto = new Producto();
                producto.setIdProducto(1L);
                producto.setCategoria(categoria);
                producto.setMarca(marca);
                producto.setNombre("Polo Blue");
                producto.setPrecio(new BigDecimal("64000"));
                producto.setStock(15);
                producto.setActivo(true);
                producto.setDestacado(false);
        }

        @Test
        void listarProductos_debeRetornarProductosActivos() {

                when(productoRepository.findByActivoTrue())
                        .thenReturn(List.of(producto));

                List<ProductoDTO> resultado =
                        productoService.listarProductos();

                assertEquals(1, resultado.size());
                assertEquals("Polo Blue", resultado.get(0).getNombre());
                assertEquals("Masculino", resultado.get(0).getNombreCategoria());

                verify(productoRepository).findByActivoTrue();
        }

        @Test
        void buscarPorId_debeRetornarProductoExistente() {

                when(productoRepository.findById(1L))
                        .thenReturn(Optional.of(producto));

                ProductoDTO resultado =
                        productoService.buscarPorId(1L);

                assertNotNull(resultado);
                assertEquals(1L, resultado.getIdProducto());
                assertEquals("Polo Blue", resultado.getNombre());
                assertEquals("Ralph Lauren", resultado.getNombreMarca());

                verify(productoRepository).findById(1L);
        }

        @Test
        void buscarPorId_debeLanzarNotFoundException() {

                when(productoRepository.findById(999L))
                        .thenReturn(Optional.empty());

                NotFoundException excepcion = assertThrows(
                        NotFoundException.class,
                        () -> productoService.buscarPorId(999L)
                );

                assertEquals(
                        "Producto no encontrado: 999",
                        excepcion.getMessage()
                );

                verify(productoRepository).findById(999L);
        }

        @Test
        void crearProducto_debeRechazarPrecioNegativo() {

                ProductoDTO dto = new ProductoDTO();

                dto.setIdCategoria(1L);
                dto.setIdMarca(3L);
                dto.setNombre("Producto de prueba");
                dto.setPrecio(new BigDecimal("-1000"));
                dto.setStock(10);

                IllegalArgumentException excepcion = assertThrows(
                        IllegalArgumentException.class,
                        () -> productoService.crearProducto(dto)
                );

                assertEquals(
                        "El precio debe ser mayor o igual a cero",
                        excepcion.getMessage()
                );

                verify(productoRepository, never()).save(any(Producto.class));
        }

        @Test
        void crearProducto_debeGuardarProductoCorrectamente() {

        ProductoDTO dto = new ProductoDTO();
        dto.setIdCategoria(1L);
        dto.setIdMarca(3L);
        dto.setNombre("Polo Blue");
        dto.setPrecio(new BigDecimal("64000"));
        dto.setStock(15);

        when(categoriaRepository.findById(1L))
                .thenReturn(Optional.of(producto.getCategoria()));

        when(marcaRepository.findById(3L))
                .thenReturn(Optional.of(producto.getMarca()));

        when(productoRepository.save(any(Producto.class)))
                .thenAnswer(invocacion -> {
                        Producto guardado = invocacion.getArgument(0);
                        guardado.setIdProducto(1L);
                        return guardado;
                });

        ProductoDTO resultado = productoService.crearProducto(dto);

        assertNotNull(resultado);
        assertEquals(1L, resultado.getIdProducto());
        assertEquals("Polo Blue", resultado.getNombre());
        assertEquals(new BigDecimal("64000"), resultado.getPrecio());

        verify(productoRepository).save(any(Producto.class));
        }

        @Test
        void actualizarProducto_debeModificarProductoExistente() {

        ProductoDTO dto = new ProductoDTO();
        dto.setIdCategoria(1L);
        dto.setIdMarca(3L);
        dto.setNombre("Polo Blue Actualizado");
        dto.setPrecio(new BigDecimal("70000"));
        dto.setStock(20);

        when(productoRepository.findById(1L))
                .thenReturn(Optional.of(producto));

        when(categoriaRepository.findById(1L))
                .thenReturn(Optional.of(producto.getCategoria()));

        when(marcaRepository.findById(3L))
                .thenReturn(Optional.of(producto.getMarca()));

        when(productoRepository.save(any(Producto.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        ProductoDTO resultado =
                productoService.actualizarProducto(1L, dto);

        assertEquals("Polo Blue Actualizado", resultado.getNombre());
        assertEquals(new BigDecimal("70000"), resultado.getPrecio());
        assertEquals(20, resultado.getStock());

        verify(productoRepository).save(producto);
        }

        @Test
        void eliminarProducto_debeDesactivarProducto() {

        when(productoRepository.findById(1L))
                .thenReturn(Optional.of(producto));

        productoService.eliminarProducto(1L);

        assertFalse(producto.getActivo());

        verify(productoRepository).save(producto);
        verify(productoRepository, never()).deleteById(anyLong());
        }
}
