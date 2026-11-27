package com.bergenperfumes.bergen_backend.service;

import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.Mock;
import org.mockito.InjectMocks;
import jakarta.persistence.EntityManager;
import com.bergenperfumes.bergen_backend.repository.PedidoRepository;
import com.bergenperfumes.bergen_backend.repository.DetallePedidoRepository;
import com.bergenperfumes.bergen_backend.repository.DireccionRepository;
import com.bergenperfumes.bergen_backend.repository.EstadoRepository;
import com.bergenperfumes.bergen_backend.repository.MetodoPagoRepository;
import com.bergenperfumes.bergen_backend.repository.MetodoEnvioRepository;
import com.bergenperfumes.bergen_backend.repository.CarritoRepository;
import com.bergenperfumes.bergen_backend.repository.CarritoItemRepository;
import com.bergenperfumes.bergen_backend.repository.ProductoRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import com.bergenperfumes.bergen_backend.model.Usuario;
import com.bergenperfumes.bergen_backend.model.Carrito;
import com.bergenperfumes.bergen_backend.model.CarritoItem;
import com.bergenperfumes.bergen_backend.model.Producto;
import com.bergenperfumes.bergen_backend.model.Direccion;
import com.bergenperfumes.bergen_backend.model.Estado;
import com.bergenperfumes.bergen_backend.model.MetodoPago;
import com.bergenperfumes.bergen_backend.model.MetodoEnvio;
import com.bergenperfumes.bergen_backend.dto.pedido.CrearPedidoDTO;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.bergenperfumes.bergen_backend.model.Pedido;
import com.bergenperfumes.bergen_backend.model.DetallePedido;
import com.bergenperfumes.bergen_backend.dto.pedido.PedidoDTO;
import jakarta.persistence.LockModeType;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import com.bergenperfumes.bergen_backend.exception.NotFoundException;

@ExtendWith(MockitoExtension.class)

class PedidoServiceTest {
    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private DetallePedidoRepository detallePedidoRepository;

    @Mock
    private DireccionRepository direccionRepository;

    @Mock
    private EstadoRepository estadoRepository;

    @Mock
    private MetodoPagoRepository metodoPagoRepository;

    @Mock
    private MetodoEnvioRepository metodoEnvioRepository;

    @Mock
    private CarritoRepository carritoRepository;

    @Mock
    private CarritoItemRepository carritoItemRepository;

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private PedidoService pedidoService;
    private Usuario usuario;
    private Carrito carrito;
    private CarritoItem item;
    private Producto producto;
    private Direccion direccion;
    private Estado estado;
    private MetodoPago metodoPago;
    private MetodoEnvio metodoEnvio;
    private CrearPedidoDTO dto;

    @BeforeEach
    void configurar() {
        ReflectionTestUtils.setField(pedidoService, "entityManager", entityManager);
        usuario = new Usuario();
        usuario.setIdUsuario(1L);

        carrito = new Carrito();
        carrito.setIdCarrito(10L);
        carrito.setUsuario(usuario);

        producto = new Producto();
        producto.setIdProducto(12L);
        producto.setNombre("Perfume de prueba");
        producto.setPrecio(new BigDecimal("49990"));
        producto.setStock(5);
        producto.setActivo(true);

        item = new CarritoItem();
        item.setCarrito(carrito);
        item.setProducto(producto);
        item.setCantidad(2);

        direccion = new Direccion();
        direccion.setIdDireccion(1L);
        direccion.setUsuario(usuario);
        direccion.setActiva(true);

        estado = new Estado();
        estado.setIdEstado(1L);
        estado.setNombre("PENDIENTE_PAGO");

        metodoPago = new MetodoPago();
        metodoPago.setIdMetodoPago(1L);
        metodoPago.setNombre("Transferencia");
        metodoPago.setActivo(true);

        metodoEnvio = new MetodoEnvio();
        metodoEnvio.setIdMetodoEnvio(1L);
        metodoEnvio.setNombre("Despacho a domicilio");
        metodoEnvio.setCosto(new BigDecimal("3990"));
        metodoEnvio.setActivo(true);

        dto = new CrearPedidoDTO();
        dto.setIdDireccion(1L);
        dto.setIdMetodoPago(1L);
        dto.setIdMetodoEnvio(1L);
    }

    // Verificar que no se pueda crear un pedido con el carrito vacío
    @Test
    void crearPedidoConCarritoVacioLanzaExcepcion() {

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(List.of());

        assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.crearPedido(1L, dto)
        );

        verify(pedidoRepository, never()).save(any());
        verify(detallePedidoRepository, never()).saveAll(any());
        verify(productoRepository, never()).save(any());
        verify(carritoItemRepository, never()).deleteAll(any());
    }

    // Verificar que no se pueda crear un pedido con stock insuficiente
    @Test
    void crearPedidoConStockInsuficienteLanzaExcepcion() {

        item.setCantidad(6);

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(new ArrayList<>(List.of(item)));

        when(metodoPagoRepository.findByIdMetodoPagoAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoPago));

        when(metodoEnvioRepository.findByIdMetodoEnvioAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoEnvio));

        when(direccionRepository
                .findByIdDireccionAndUsuario_IdUsuarioAndActivaTrue(1L, 1L))
                .thenReturn(Optional.of(direccion));

        when(estadoRepository.findByNombreIgnoreCase("PENDIENTE_PAGO"))
                .thenReturn(Optional.of(estado));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.crearPedido(1L, dto)
        );

        assertEquals(
                "Stock insuficiente para el producto Perfume de prueba",
                excepcion.getMessage()
        );

        assertEquals(5, producto.getStock());

        verify(pedidoRepository, never()).save(any());
        verify(detallePedidoRepository, never()).saveAll(any());
        verify(productoRepository, never()).save(any());
        verify(carritoItemRepository, never()).deleteAll(any());
    }  

    // Verificar que no se pueda crear un pedido con un producto inactivo
    @Test
    void crearPedidoConProductoInactivoLanzaExcepcion() {

        producto.setActivo(false);

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(new ArrayList<>(List.of(item)));

        when(metodoPagoRepository.findByIdMetodoPagoAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoPago));

        when(metodoEnvioRepository.findByIdMetodoEnvioAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoEnvio));

        when(direccionRepository
                .findByIdDireccionAndUsuario_IdUsuarioAndActivaTrue(1L, 1L))
                .thenReturn(Optional.of(direccion));

        when(estadoRepository.findByNombreIgnoreCase("PENDIENTE_PAGO"))
                .thenReturn(Optional.of(estado));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.crearPedido(1L, dto)
        );

        assertEquals(
                "El producto Perfume de prueba no está disponible",
                excepcion.getMessage()
        );

        assertEquals(5, producto.getStock());

        verify(pedidoRepository, never()).save(any());
        verify(detallePedidoRepository, never()).saveAll(any());
        verify(productoRepository, never()).save(any());
        verify(carritoItemRepository, never()).deleteAll(any());
    }

    // Verificar que no se pueda crear un pedido con una cantidad inválida
    @Test
    void crearPedidoConCantidadInvalidaLanzaExcepcion() {

        item.setCantidad(0);

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(new ArrayList<>(List.of(item)));

        when(metodoPagoRepository.findByIdMetodoPagoAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoPago));

        when(metodoEnvioRepository.findByIdMetodoEnvioAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoEnvio));

        when(direccionRepository
                .findByIdDireccionAndUsuario_IdUsuarioAndActivaTrue(1L, 1L))
                .thenReturn(Optional.of(direccion));

        when(estadoRepository.findByNombreIgnoreCase("PENDIENTE_PAGO"))
                .thenReturn(Optional.of(estado));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.crearPedido(1L, dto)
        );

        assertEquals(
                "La cantidad solicitada no es válida",
                excepcion.getMessage()
        );

        assertEquals(5, producto.getStock());

        verify(pedidoRepository, never()).save(any());
        verify(detallePedidoRepository, never()).saveAll(any());
        verify(productoRepository, never()).save(any());
        verify(carritoItemRepository, never()).deleteAll(any());
    }  

    // Verificar que no se pueda crear un pedido con una dirección inválida
    @Test
    void crearPedidoConDireccionInvalidaLanzaExcepcion() {

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(new ArrayList<>(List.of(item)));

        when(metodoPagoRepository.findByIdMetodoPagoAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoPago));

        when(metodoEnvioRepository.findByIdMetodoEnvioAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoEnvio));

        when(direccionRepository
                .findByIdDireccionAndUsuario_IdUsuarioAndActivaTrue(1L, 1L))
                .thenReturn(Optional.empty());

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.crearPedido(1L, dto)
        );

        assertEquals(
                "La dirección seleccionada no es válida",
                excepcion.getMessage()
        );

        assertEquals(5, producto.getStock());

        verify(pedidoRepository, never()).save(any());
        verify(detallePedidoRepository, never()).saveAll(any());
        verify(productoRepository, never()).save(any());
        verify(carritoItemRepository, never()).deleteAll(any());
    }

    // Verificar que no se pueda crear un pedido con un método de pago inválido
    @Test
    void crearPedidoConMetodoPagoInvalidoLanzaExcepcion() {

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(new ArrayList<>(List.of(item)));

        when(metodoPagoRepository.findByIdMetodoPagoAndActivoTrue(1L))
                .thenReturn(Optional.empty());

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.crearPedido(1L, dto)
        );

        assertEquals(
                "El método de pago seleccionado no es válido",
                excepcion.getMessage()
        );

        assertEquals(5, producto.getStock());

        verify(pedidoRepository, never()).save(any());
        verify(detallePedidoRepository, never()).saveAll(any());
        verify(productoRepository, never()).save(any());
        verify(carritoItemRepository, never()).deleteAll(any());
    }

    // Verificar que no se pueda crear un pedido con un método de envío inválido
    @Test
    void crearPedidoConMetodoEnvioInvalidoLanzaExcepcion() {

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(new ArrayList<>(List.of(item)));

        when(metodoPagoRepository.findByIdMetodoPagoAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoPago));

        when(metodoEnvioRepository.findByIdMetodoEnvioAndActivoTrue(1L))
                .thenReturn(Optional.empty());

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.crearPedido(1L, dto)
        );

        assertEquals(
                "El método de envío seleccionado no es válido",
                excepcion.getMessage()
        );

        assertEquals(5, producto.getStock());

        verify(pedidoRepository, never()).save(any());
        verify(detallePedidoRepository, never()).saveAll(any());
        verify(productoRepository, never()).save(any());
        verify(carritoItemRepository, never()).deleteAll(any());
    }

    // Verificar la creación correcta de un pedido
   @Test
    void crearPedidoCorrectamente() {

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(new ArrayList<>(List.of(item)));

        when(metodoPagoRepository.findByIdMetodoPagoAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoPago));

        when(metodoEnvioRepository.findByIdMetodoEnvioAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoEnvio));

        when(direccionRepository
                .findByIdDireccionAndUsuario_IdUsuarioAndActivaTrue(1L, 1L))
                .thenReturn(Optional.of(direccion));

        when(estadoRepository.findByNombreIgnoreCase("PENDIENTE_PAGO"))
                .thenReturn(Optional.of(estado));

        // Simular el registro del pedido y sus detalles
        when(pedidoRepository.save(any(Pedido.class)))
                .thenAnswer(invocation -> {
                        Pedido pedido = invocation.getArgument(0);
                        pedido.setIdPedido(100L);
                        return pedido;
                });

        when(detallePedidoRepository.saveAll(any()))
                .thenAnswer(invocation -> {
                        List<DetallePedido> detalles = invocation.getArgument(0);
                        detalles.get(0).setIdDetalle(1L);
                        return detalles;
                });

        PedidoDTO resultado = pedidoService.crearPedido(1L, dto);

        // Verificar los datos y totales del pedido
        assertEquals(100L, resultado.getIdPedido());
        assertEquals(1L, resultado.getIdUsuario());
        assertEquals("PENDIENTE_PAGO", resultado.getEstado());

        assertEquals(
                0,
                resultado.getSubtotal().compareTo(new BigDecimal("99980"))
        );

        assertEquals(
                0,
                resultado.getCostoEnvio().compareTo(new BigDecimal("3990"))
        );

        assertEquals(
                0,
                resultado.getTotal().compareTo(new BigDecimal("103970"))
        );

        // Verificar los detalles del pedido
        assertEquals(1, resultado.getDetalles().size());
        assertEquals(12L, resultado.getDetalles().get(0).getIdProducto());
        assertEquals(2, resultado.getDetalles().get(0).getCantidad());

        assertEquals(
                0,
                resultado.getDetalles().get(0).getPrecioUnitario()
                        .compareTo(new BigDecimal("49990"))
        );

        // Verificar el descuento de stock y vaciado del carrito
        assertEquals(3, producto.getStock());

        verify(pedidoRepository).save(any(Pedido.class));
        verify(detallePedidoRepository).saveAll(any());
        verify(productoRepository).save(producto);
        verify(carritoItemRepository).deleteAll(List.of(item));
        verify(carritoRepository).save(carrito);

        // Verificar las solicitudes de bloqueo
        verify(entityManager).refresh(carrito, LockModeType.PESSIMISTIC_WRITE);
        verify(entityManager).refresh(producto, LockModeType.PESSIMISTIC_WRITE);
   }

   // Verificar que el pedido utilice el precio de oferta del producto
    @Test
    void crearPedidoConPrecioOfertaCalculaTotalCorrectamente() {

        producto.setPrecioOferta(new BigDecimal("39990"));

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(new ArrayList<>(List.of(item)));

        when(metodoPagoRepository.findByIdMetodoPagoAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoPago));

        when(metodoEnvioRepository.findByIdMetodoEnvioAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoEnvio));

        when(direccionRepository
                .findByIdDireccionAndUsuario_IdUsuarioAndActivaTrue(1L, 1L))
                .thenReturn(Optional.of(direccion));

        when(estadoRepository.findByNombreIgnoreCase("PENDIENTE_PAGO"))
                .thenReturn(Optional.of(estado));

        when(pedidoRepository.save(any(Pedido.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(detallePedidoRepository.saveAll(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PedidoDTO resultado = pedidoService.crearPedido(1L, dto);

        // Verificar los totales utilizando el precio de oferta
        assertEquals(
                0,
                resultado.getSubtotal().compareTo(new BigDecimal("79980"))
        );

        assertEquals(
                0,
                resultado.getTotal().compareTo(new BigDecimal("83970"))
        );

        assertEquals(
                0,
                resultado.getDetalles().get(0).getPrecioUnitario()
                        .compareTo(new BigDecimal("39990"))
        );

        assertEquals(3, producto.getStock());

        verify(detallePedidoRepository).saveAll(any());
    }

    // Verificar que el despacho a domicilio requiera una dirección
    @Test
    void crearPedidoSinDireccionParaDespachoLanzaExcepcion() {

        dto.setIdDireccion(null);

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(new ArrayList<>(List.of(item)));

        when(metodoPagoRepository.findByIdMetodoPagoAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoPago));

        when(metodoEnvioRepository.findByIdMetodoEnvioAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoEnvio));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> pedidoService.crearPedido(1L, dto)
        );

        assertEquals(
                "La dirección es obligatoria para el despacho a domicilio",
                excepcion.getMessage()
        );

        assertEquals(5, producto.getStock());

        verifyNoInteractions(direccionRepository);
        verify(pedidoRepository, never()).save(any());
        verify(detallePedidoRepository, never()).saveAll(any());
        verify(productoRepository, never()).save(any());
        verify(carritoItemRepository, never()).deleteAll(any());
    }

    // Verifica que el retiro en tienda no requiera una dirección
   @Test
    void crearPedidoConRetiroEnTiendaSinDireccion() {

        dto.setIdDireccion(null);

        metodoEnvio.setNombre("Retiro en tienda");
        metodoEnvio.setCosto(BigDecimal.ZERO);

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(new ArrayList<>(List.of(item)));

        when(metodoPagoRepository.findByIdMetodoPagoAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoPago));

        when(metodoEnvioRepository.findByIdMetodoEnvioAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoEnvio));

        when(estadoRepository.findByNombreIgnoreCase("PENDIENTE_PAGO"))
                .thenReturn(Optional.of(estado));

        when(pedidoRepository.save(any(Pedido.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(detallePedidoRepository.saveAll(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PedidoDTO resultado = pedidoService.crearPedido(1L, dto);

        // Verifica los datos del retiro en tienda
        assertNull(resultado.getIdDireccion());
        assertEquals("Retiro en tienda", resultado.getMetodoEnvio());

        assertEquals(
                0,
                resultado.getCostoEnvio().compareTo(BigDecimal.ZERO)
        );

        assertEquals(
                0,
                resultado.getTotal().compareTo(new BigDecimal("99980"))
        );

        assertEquals(3, producto.getStock());

        verifyNoInteractions(direccionRepository);
        verify(pedidoRepository).save(any(Pedido.class));
        verify(carritoItemRepository).deleteAll(List.of(item));
    }
        
        // Verificar que el usuario pueda consultar su historial de pedidos
    @Test
    void obtenerPedidosUsuarioRetornaHistorial() {

        Pedido pedido = new Pedido();
        pedido.setIdPedido(100L);
        pedido.setUsuario(usuario);
        pedido.setEstado(estado);
        pedido.setSubtotal(new BigDecimal("99980"));
        pedido.setCostoEnvio(new BigDecimal("3990"));
        pedido.setTotal(new BigDecimal("103970"));

        DetallePedido detalle = new DetallePedido();
        detalle.setIdDetalle(1L);
        detalle.setPedido(pedido);
        detalle.setProducto(producto);
        detalle.setCantidad(2);
        detalle.setPrecioUnitario(new BigDecimal("49990"));

        when(pedidoRepository
                .findByUsuario_IdUsuarioOrderByFechaCreacionDesc(1L))
                .thenReturn(List.of(pedido));

        when(detallePedidoRepository.findByPedido_IdPedido(100L))
                .thenReturn(List.of(detalle));

        List<PedidoDTO> resultado =
                pedidoService.obtenerPedidosUsuario(1L);

        // Verificar los pedidos del usuario
        assertEquals(1, resultado.size());
        assertEquals(100L, resultado.get(0).getIdPedido());
        assertEquals(1L, resultado.get(0).getIdUsuario());
        assertEquals("PENDIENTE_PAGO", resultado.get(0).getEstado());

        assertEquals(
                0,
                resultado.get(0).getTotal()
                        .compareTo(new BigDecimal("103970"))
        );

        assertEquals(1, resultado.get(0).getDetalles().size());
        assertEquals(12L, resultado.get(0).getDetalles().get(0).getIdProducto());

        verify(pedidoRepository)
                .findByUsuario_IdUsuarioOrderByFechaCreacionDesc(1L);

        verify(detallePedidoRepository)
                .findByPedido_IdPedido(100L);
   }

    // Verificar que el usuario sin pedidos obtenga un historial vacío
    @Test
    void obtenerPedidosUsuarioSinPedidosRetornaListaVacia() {

        when(pedidoRepository
                .findByUsuario_IdUsuarioOrderByFechaCreacionDesc(1L))
                .thenReturn(List.of());

        List<PedidoDTO> resultado =
                pedidoService.obtenerPedidosUsuario(1L);

        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());

        verify(pedidoRepository)
                .findByUsuario_IdUsuarioOrderByFechaCreacionDesc(1L);

        verifyNoInteractions(detallePedidoRepository);
    }

    // Verificar que el usuario pueda consultar un pedido propio
    @Test
    void obtenerPedidoUsuarioRetornaPedidoPropio() {

        Pedido pedido = new Pedido();
        pedido.setIdPedido(100L);
        pedido.setUsuario(usuario);
        pedido.setEstado(estado);
        pedido.setSubtotal(new BigDecimal("99980"));
        pedido.setCostoEnvio(new BigDecimal("3990"));
        pedido.setTotal(new BigDecimal("103970"));

        DetallePedido detalle = new DetallePedido();
        detalle.setIdDetalle(1L);
        detalle.setPedido(pedido);
        detalle.setProducto(producto);
        detalle.setCantidad(2);
        detalle.setPrecioUnitario(new BigDecimal("49990"));

        when(pedidoRepository.findByIdPedidoAndUsuario_IdUsuario(100L, 1L))
                .thenReturn(Optional.of(pedido));

        when(detallePedidoRepository.findByPedido_IdPedido(100L))
                .thenReturn(List.of(detalle));

        PedidoDTO resultado =
                pedidoService.obtenerPedidoUsuario(100L, 1L);

        // Verificar los datos del pedido consultado
        assertEquals(100L, resultado.getIdPedido());
        assertEquals(1L, resultado.getIdUsuario());
        assertEquals("PENDIENTE_PAGO", resultado.getEstado());
        assertEquals(1, resultado.getDetalles().size());

        assertEquals(
                0,
                resultado.getTotal().compareTo(new BigDecimal("103970"))
        );

        verify(pedidoRepository)
                .findByIdPedidoAndUsuario_IdUsuario(100L, 1L);

        verify(detallePedidoRepository)
                .findByPedido_IdPedido(100L);
    }

    // Verificar que el usuario no pueda consultar pedidos ajenos
   @Test
    void obtenerPedidoUsuarioAjenoLanzaNotFound() {

        when(pedidoRepository.findByIdPedidoAndUsuario_IdUsuario(100L, 2L))
                .thenReturn(Optional.empty());

        NotFoundException excepcion = assertThrows(
                NotFoundException.class,
                () -> pedidoService.obtenerPedidoUsuario(100L, 2L)
        );

        assertEquals(
                "Pedido no encontrado",
                excepcion.getMessage()
        );

        verify(pedidoRepository)
                .findByIdPedidoAndUsuario_IdUsuario(100L, 2L);

        verifyNoInteractions(detallePedidoRepository);
    }

    // Verificar que el vendedor pueda consultar todos los pedidos
    @Test
    void obtenerPedidosVendedorRetornaTodosLosPedidos() {

        Usuario segundoUsuario = new Usuario();
        segundoUsuario.setIdUsuario(2L);

        Pedido primerPedido = new Pedido();
        primerPedido.setIdPedido(100L);
        primerPedido.setUsuario(usuario);
        primerPedido.setEstado(estado);

        Pedido segundoPedido = new Pedido();
        segundoPedido.setIdPedido(101L);
        segundoPedido.setUsuario(segundoUsuario);
        segundoPedido.setEstado(estado);

        when(pedidoRepository.findAllByOrderByFechaCreacionDesc())
                .thenReturn(List.of(segundoPedido, primerPedido));

        when(detallePedidoRepository.findByPedido_IdPedido(100L))
                .thenReturn(List.of());

        when(detallePedidoRepository.findByPedido_IdPedido(101L))
                .thenReturn(List.of());

        List<PedidoDTO> resultado =
                pedidoService.obtenerPedidosVendedor();

        // Verificar los pedidos de diferentes usuarios
        assertEquals(2, resultado.size());

        assertEquals(101L, resultado.get(0).getIdPedido());
        assertEquals(2L, resultado.get(0).getIdUsuario());

        assertEquals(100L, resultado.get(1).getIdPedido());
        assertEquals(1L, resultado.get(1).getIdUsuario());

        verify(pedidoRepository).findAllByOrderByFechaCreacionDesc();

        verify(detallePedidoRepository).findByPedido_IdPedido(100L);
        verify(detallePedidoRepository).findByPedido_IdPedido(101L);
    }

    // Verificar que el vendedor pueda consultar un pedido específico
    @Test
        void obtenerPedidoVendedorRetornaPedido() {

        Pedido pedido = new Pedido();
        pedido.setIdPedido(100L);
        pedido.setUsuario(usuario);
        pedido.setEstado(estado);
        pedido.setSubtotal(new BigDecimal("99980"));
        pedido.setCostoEnvio(new BigDecimal("3990"));
        pedido.setTotal(new BigDecimal("103970"));

        DetallePedido detalle = new DetallePedido();
        detalle.setIdDetalle(1L);
        detalle.setPedido(pedido);
        detalle.setProducto(producto);
        detalle.setCantidad(2);
        detalle.setPrecioUnitario(new BigDecimal("49990"));

        when(pedidoRepository.findById(100L))
                .thenReturn(Optional.of(pedido));

        when(detallePedidoRepository.findByPedido_IdPedido(100L))
                .thenReturn(List.of(detalle));

        PedidoDTO resultado = pedidoService.obtenerPedidoVendedor(100L);

        assertEquals(100L, resultado.getIdPedido());
        assertEquals(1L, resultado.getIdUsuario());
        assertEquals("PENDIENTE_PAGO", resultado.getEstado());
        assertEquals(1, resultado.getDetalles().size());

        assertEquals(
                0,
                resultado.getTotal().compareTo(new BigDecimal("103970"))
        );

        verify(pedidoRepository).findById(100L);
        verify(detallePedidoRepository).findByPedido_IdPedido(100L);
    }

    // Verificar que la consulta de un pedido inexistente genere una excepción
    @Test
    void obtenerPedidoVendedorInexistenteLanzaNotFound() {

        when(pedidoRepository.findById(999L))
                .thenReturn(Optional.empty());

        NotFoundException excepcion = assertThrows(
                NotFoundException.class,
                () -> pedidoService.obtenerPedidoVendedor(999L)
        );

        assertEquals("Pedido no encontrado", excepcion.getMessage());

        verify(pedidoRepository).findById(999L);
        verifyNoInteractions(detallePedidoRepository);
    }

    // Verificar que la creación del pedido se interrumpa si falla el registro de sus detalles
    @Test
    void crearPedidoConFalloAlGuardarDetallesLanzaExcepcion() {

        when(carritoRepository.findByUsuario_IdUsuario(1L))
                .thenReturn(Optional.of(carrito));

        when(carritoItemRepository.findByCarrito_IdCarrito(10L))
                .thenReturn(new ArrayList<>(List.of(item)));

        when(metodoPagoRepository.findByIdMetodoPagoAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoPago));

        when(metodoEnvioRepository.findByIdMetodoEnvioAndActivoTrue(1L))
                .thenReturn(Optional.of(metodoEnvio));

        when(direccionRepository
                .findByIdDireccionAndUsuario_IdUsuarioAndActivaTrue(1L, 1L))
                .thenReturn(Optional.of(direccion));

        when(estadoRepository.findByNombreIgnoreCase("PENDIENTE_PAGO"))
                .thenReturn(Optional.of(estado));

        when(pedidoRepository.save(any(Pedido.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Simular un fallo al guardar los detalles del pedido
        when(detallePedidoRepository.saveAll(any()))
                .thenThrow(new RuntimeException("Error al guardar los detalles"));

        RuntimeException excepcion = assertThrows(
                RuntimeException.class,
                () -> pedidoService.crearPedido(1L, dto)
        );

        assertEquals(
                "Error al guardar los detalles",
                excepcion.getMessage()
        );

        // Verificar que no se modifique el stock ni se vacíe el carrito
        assertEquals(5, producto.getStock());

        verify(pedidoRepository).save(any(Pedido.class));
        verify(detallePedidoRepository).saveAll(any());
        verify(productoRepository, never()).save(any());
        verify(carritoItemRepository, never()).deleteAll(any());
        verify(carritoRepository, never()).save(any());
    }

}       
