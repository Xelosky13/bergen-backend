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

import com.bergenperfumes.bergen_backend.dto.CarritoDTO;
import com.bergenperfumes.bergen_backend.exception.NotFoundException;
import com.bergenperfumes.bergen_backend.model.Carrito;
import com.bergenperfumes.bergen_backend.model.CarritoItem;
import com.bergenperfumes.bergen_backend.model.Marca;
import com.bergenperfumes.bergen_backend.model.Producto;
import com.bergenperfumes.bergen_backend.model.Usuario;
import com.bergenperfumes.bergen_backend.repository.CarritoItemRepository;
import com.bergenperfumes.bergen_backend.repository.CarritoRepository;
import com.bergenperfumes.bergen_backend.repository.ImagenRepository;
import com.bergenperfumes.bergen_backend.repository.ProductoRepository;
import com.bergenperfumes.bergen_backend.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class CarritoServiceTest {

    @Mock
    private CarritoRepository carritoRepository;

    @Mock
    private CarritoItemRepository carritoItemRepository;

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ImagenRepository imagenRepository;

    @InjectMocks
    private CarritoService carritoService;

    private Carrito carrito;
    private Producto producto;

    @BeforeEach
    void configurar() {

        Usuario usuario = new Usuario();
        usuario.setIdUsuario(1L);

        carrito = new Carrito();
        carrito.setIdCarrito(10L);
        carrito.setUsuario(usuario);

        Marca marca = new Marca();
        marca.setNombre("Bergen");

        producto = new Producto();
        producto.setIdProducto(12L);
        producto.setNombre("Perfume de prueba");
        producto.setPrecio(new BigDecimal("49990"));
        producto.setStock(5);
        producto.setActivo(true);
        producto.setMarca(marca);
    }

    @Test
    void obtenerCarritoSinRegistroRetornaCarritoVacio() {

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.empty());

        CarritoDTO resultado = carritoService.obtenerCarrito(1L);

        assertNull(resultado.getIdCarrito());
        assertTrue(resultado.getItems().isEmpty());
        assertEquals(0, resultado.getCantidadTotal());

        assertEquals(
                0,
                resultado.getTotal().compareTo(BigDecimal.ZERO)
        );
    }

    @Test
    void agregarProductoNuevoGuardaItem() {

        when(productoRepository.findById(12L))
                .thenReturn(Optional.of(producto));

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(List.of());

        when(imagenRepository
                .findFirstByProducto_IdProductoAndPrincipalTrueOrderByOrdenAsc(12L))
                .thenReturn(Optional.empty());

        CarritoDTO resultado =
                carritoService.agregarProducto(1L, 12L, 2);

        verify(carritoItemRepository).save(argThat(item ->
                item.getProducto().getIdProducto().equals(12L)
                        && item.getCantidad() == 2
        ));

        assertEquals(1, resultado.getItems().size());
        assertEquals(2, resultado.getCantidadTotal());

        verify(carritoItemRepository)
                .findByCarrito_IdCarrito(10L);
    }

    @Test
    void agregarProductoExistenteAumentaCantidad() {

        CarritoItem item = new CarritoItem();
        item.setCarrito(carrito);
        item.setProducto(producto);
        item.setCantidad(2);

        when(productoRepository.findById(12L))
                .thenReturn(Optional.of(producto));

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(List.of(item));

        when(imagenRepository
                .findFirstByProducto_IdProductoAndPrincipalTrueOrderByOrdenAsc(12L))
                .thenReturn(Optional.empty());

        CarritoDTO resultado =
                carritoService.agregarProducto(1L, 12L, 2);

        assertEquals(4, item.getCantidad());
        assertEquals(4, resultado.getCantidadTotal());

        verify(carritoItemRepository).save(item);

        verify(carritoItemRepository)
                .findByCarrito_IdCarrito(10L);
    }

    @Test
    void agregarProductoSuperandoStockLanzaExcepcion() {

        when(productoRepository.findById(12L))
                .thenReturn(Optional.of(producto));

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(List.of());

        assertThrows(
                IllegalArgumentException.class,
                () -> carritoService.agregarProducto(1L, 12L, 6)
        );

        verify(carritoItemRepository, never()).save(any());
    }

    @Test
    void agregarCantidadInvalidaLanzaExcepcion() {

        assertThrows(
                IllegalArgumentException.class,
                () -> carritoService.agregarProducto(1L, 12L, 0)
        );

        verifyNoInteractions(
                productoRepository,
                carritoItemRepository
        );
    }

    @Test
    void agregarProductoInexistenteLanzaNotFound() {

        when(productoRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                NotFoundException.class,
                () -> carritoService.agregarProducto(1L, 99L, 1)
        );
    }

    @Test
    void cambiarCantidadActualizaItem() {

        CarritoItem item = new CarritoItem();
        item.setCarrito(carrito);
        item.setProducto(producto);
        item.setCantidad(1);

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(List.of(item));

        when(imagenRepository
                .findFirstByProducto_IdProductoAndPrincipalTrueOrderByOrdenAsc(12L))
                .thenReturn(Optional.empty());

        CarritoDTO resultado =
                carritoService.cambiarCantidad(1L, 12L, 3);

        assertEquals(3, item.getCantidad());
        assertEquals(3, resultado.getCantidadTotal());

        verify(carritoItemRepository).save(item);

        verify(carritoItemRepository)
                .findByCarrito_IdCarrito(10L);
    }

    @Test
    void eliminarProductoEliminaItem() {

        CarritoItem item = new CarritoItem();
        item.setCarrito(carrito);
        item.setProducto(producto);
        item.setCantidad(1);

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository
                .findByCarrito_IdCarritoAndProducto_IdProducto(10L, 12L))
                .thenReturn(Optional.of(item));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(List.of());

        carritoService.eliminarProducto(1L, 12L);

        verify(carritoItemRepository).delete(item);
    }

    @Test
    void vaciarCarritoEliminaTodosLosItems() {

        CarritoItem item = new CarritoItem();
        item.setCarrito(carrito);
        item.setProducto(producto);
        item.setCantidad(2);

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(
                        List.of(item),
                        List.of()
                );

        carritoService.vaciarCarrito(1L);

        verify(carritoItemRepository).deleteAll(List.of(item));
        verify(carritoItemRepository).flush();
    }

    @Test
    void obtenerCarritoCalculaTotalCorrectamente() {

        CarritoItem item = new CarritoItem();
        item.setCarrito(carrito);
        item.setProducto(producto);
        item.setCantidad(2);

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(List.of(item));

        when(imagenRepository
                .findFirstByProducto_IdProductoAndPrincipalTrueOrderByOrdenAsc(12L))
                .thenReturn(Optional.empty());

        CarritoDTO resultado = carritoService.obtenerCarrito(1L);

        assertEquals(1, resultado.getItems().size());
        assertEquals(2, resultado.getCantidadTotal());

        assertEquals(
                0,
                resultado.getTotal().compareTo(new BigDecimal("99980"))
        );
    }
}