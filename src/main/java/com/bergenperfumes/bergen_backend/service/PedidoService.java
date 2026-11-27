package com.bergenperfumes.bergen_backend.service;

import org.springframework.stereotype.Service;

import com.bergenperfumes.bergen_backend.repository.PedidoRepository;
import com.bergenperfumes.bergen_backend.repository.DetallePedidoRepository;
import com.bergenperfumes.bergen_backend.repository.DireccionRepository;
import com.bergenperfumes.bergen_backend.repository.EstadoRepository;
import com.bergenperfumes.bergen_backend.repository.MetodoPagoRepository;
import com.bergenperfumes.bergen_backend.repository.MetodoEnvioRepository;
import com.bergenperfumes.bergen_backend.repository.CarritoRepository;
import com.bergenperfumes.bergen_backend.repository.CarritoItemRepository;
import com.bergenperfumes.bergen_backend.repository.ProductoRepository;
import com.bergenperfumes.bergen_backend.model.Carrito;
import com.bergenperfumes.bergen_backend.dto.pedido.CrearPedidoDTO;
import com.bergenperfumes.bergen_backend.dto.pedido.DetallePedidoDTO;
import com.bergenperfumes.bergen_backend.dto.pedido.PedidoDTO;
import com.bergenperfumes.bergen_backend.exception.NotFoundException;
import java.util.List;
import com.bergenperfumes.bergen_backend.model.CarritoItem;
import com.bergenperfumes.bergen_backend.model.DetallePedido;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.bergenperfumes.bergen_backend.model.Direccion;
import com.bergenperfumes.bergen_backend.model.MetodoPago;
import com.bergenperfumes.bergen_backend.model.Pedido;
import com.bergenperfumes.bergen_backend.model.Producto;
import com.bergenperfumes.bergen_backend.model.MetodoEnvio;
import com.bergenperfumes.bergen_backend.model.Estado;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;

// Gestiona la creación y consulta de pedidos de clientes y vendedores.
// Centraliza las validaciones y la lógica de negocio del módulo.
@Slf4j
@Service
@RequiredArgsConstructor
public class PedidoService {
    // Repositorios necesarios para la gestión de pedidos
    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detallePedidoRepository;
    private final DireccionRepository direccionRepository;
    private final EstadoRepository estadoRepository;
    private final MetodoPagoRepository metodoPagoRepository;
    private final MetodoEnvioRepository metodoEnvioRepository;
    private final CarritoRepository carritoRepository;
    private final CarritoItemRepository carritoItemRepository;
    private final ProductoRepository productoRepository;

    // Gestionar los bloqueos durante la creación de pedidos
    @PersistenceContext
    private EntityManager entityManager;
    

    // Crear un pedido a partir del carrito del usuario
    @Transactional 
    public PedidoDTO crearPedido(Long idUsuario, CrearPedidoDTO dto) {

        // Obtener el carrito y sus productos
        Carrito carrito = buscarCarrito(idUsuario);
        List<CarritoItem> items = obtenerItemsCarrito(carrito);

        // Validar los datos del pedido
        MetodoPago metodoPago = validarMetodoPago(dto.getIdMetodoPago());
        MetodoEnvio metodoEnvio = validarMetodoEnvio(dto.getIdMetodoEnvio());
        Direccion direccion = validarDireccion(dto.getIdDireccion(), idUsuario, metodoEnvio);
        Estado estado = obtenerEstadoInicial("PENDIENTE_PAGO");

        // Validar disponibilidad y calcular el subtotal
        validarProductosCarrito(items);
        BigDecimal subtotal = calcularSubtotalPedido(items);

        // Registrar el pedido y sus detalles
        Pedido pedido = guardarPedido(
                carrito, estado, direccion, metodoPago, metodoEnvio, subtotal
        );

        List<DetallePedido> detalles = guardarDetallesPedido(pedido, items);

        // Actualizar el inventario y vaciar el carrito
        descontarStock(items);
        vaciarCarrito(carrito, items);

        return convertirPedidoADTO(pedido, detalles);
    }


    // Obtener el historial de pedidos del usuario
    @Transactional(readOnly = true)
    public List<PedidoDTO> obtenerPedidosUsuario(Long idUsuario) {

        List<Pedido> pedidos = pedidoRepository
                .findByUsuario_IdUsuarioOrderByFechaCreacionDesc(idUsuario);

        List<PedidoDTO> pedidosDTO = new ArrayList<>();

        for (Pedido pedido : pedidos) {
            List<DetallePedido> detalles = detallePedidoRepository
                    .findByPedido_IdPedido(pedido.getIdPedido());

            pedidosDTO.add(convertirPedidoADTO(pedido, detalles));
        }

        return pedidosDTO;
    }

    // Obtener un pedido específico del usuario
    @Transactional(readOnly = true)
    public PedidoDTO obtenerPedidoUsuario(Long idPedido, Long idUsuario) {

        Pedido pedido = pedidoRepository
                .findByIdPedidoAndUsuario_IdUsuario(idPedido, idUsuario)
                .orElseThrow(() -> new NotFoundException(
                        "Pedido no encontrado"
                ));

        List<DetallePedido> detalles = detallePedidoRepository
                .findByPedido_IdPedido(pedido.getIdPedido());

        return convertirPedidoADTO(pedido, detalles);
    }

    // Obtener todos los pedidos para el vendedor
    @Transactional(readOnly = true)
    public List<PedidoDTO> obtenerPedidosVendedor() {

        List<Pedido> pedidos = pedidoRepository
                .findAllByOrderByFechaCreacionDesc();

        List<PedidoDTO> pedidosDTO = new ArrayList<>();

        for (Pedido pedido : pedidos) {
            List<DetallePedido> detalles = detallePedidoRepository
                    .findByPedido_IdPedido(pedido.getIdPedido());

            pedidosDTO.add(convertirPedidoADTO(pedido, detalles));
        }

        return pedidosDTO;
    }

    // Obtener un pedido específico para el vendedor
    @Transactional(readOnly = true)
    public PedidoDTO obtenerPedidoVendedor(Long idPedido) {

        Pedido pedido = pedidoRepository.findById(idPedido)
                .orElseThrow(() -> new NotFoundException(
                        "Pedido no encontrado"
                ));

        List<DetallePedido> detalles = detallePedidoRepository
                .findByPedido_IdPedido(pedido.getIdPedido());

        return convertirPedidoADTO(pedido, detalles);
    }

    // Buscar y bloquear el carrito durante la creación del pedido
    private Carrito buscarCarrito(Long idUsuario) {
        Carrito carrito = carritoRepository.findByUsuario_IdUsuario(idUsuario)
                .orElseThrow(() -> new NotFoundException("Carrito no encontrado para el usuario: " + idUsuario));

        entityManager.refresh(carrito, LockModeType.PESSIMISTIC_WRITE);

        return carrito;
    }

    // Obtiene los productos del carrito y validar que no esté vacío
    private List<CarritoItem> obtenerItemsCarrito(Carrito carrito) {

        List<CarritoItem> items = carritoItemRepository
                .findByCarrito_IdCarrito(carrito.getIdCarrito());

        if (items.isEmpty()) {
            throw new IllegalArgumentException(
                    "No se puede generar un pedido con el carrito vacío"
            );
        }
        items.sort(Comparator.comparing(item -> item.getProducto().getIdProducto()));
        return items;
        
    }

    // Bloquear el producto y validar su disponibilidad
    private void validarDisponibilidadProducto(CarritoItem item) {
        Producto producto = item.getProducto();

        entityManager.refresh(producto, LockModeType.PESSIMISTIC_WRITE);

        if (!Boolean.TRUE.equals(producto.getActivo())) {
            throw new IllegalArgumentException(
                    "El producto " + producto.getNombre() + " no está disponible"
            );
        }

        if (item.getCantidad() == null || item.getCantidad() <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad solicitada no es válida"
            );
        }

        if (producto.getStock() < item.getCantidad()) {
            throw new IllegalArgumentException(
                    "Stock insuficiente para el producto " + producto.getNombre()
            );
        }
    }

    // Validar la disponibilidad de todos los productos del carrito
    private void validarProductosCarrito(List<CarritoItem> items) {
        for (CarritoItem item : items) {
            validarDisponibilidadProducto(item);
        }
    }

    // Obtener el precio vigente del producto
    private BigDecimal obtenerPrecioVigente(Producto producto) {
        if (producto.getPrecioOferta() != null) {
            return producto.getPrecioOferta();
        }

        return producto.getPrecio();
    }

    // Calcular el subtotal de un producto del carrito
    private BigDecimal calcularSubtotalItem(CarritoItem item) {
        BigDecimal precio = obtenerPrecioVigente(item.getProducto());

        return precio.multiply(BigDecimal.valueOf(item.getCantidad()));
    }

    // Calcular el subtotal general del pedido
    private BigDecimal calcularSubtotalPedido(List<CarritoItem> items) {
        BigDecimal subtotal = BigDecimal.ZERO;

        for (CarritoItem item : items) {
            subtotal = subtotal.add(calcularSubtotalItem(item));
        }

        return subtotal;
    }

    // Calcular el total del pedido incluyendo el envío
    private BigDecimal calcularTotalPedido(BigDecimal subtotal, MetodoEnvio metodoEnvio) {
        return subtotal.add(metodoEnvio.getCosto());
    }
    
    // Construir y guardar el pedido
    private Pedido guardarPedido(
            Carrito carrito,
            Estado estado,
            Direccion direccion,
            MetodoPago metodoPago,
            MetodoEnvio metodoEnvio,
            BigDecimal subtotal
    ) {
        Pedido pedido = new Pedido();

        pedido.setUsuario(carrito.getUsuario());
        pedido.setEstado(estado);
        pedido.setDireccionEnvio(direccion);
        pedido.setMetodoPago(metodoPago);
        pedido.setMetodoEnvio(metodoEnvio);
        pedido.setSubtotal(subtotal);
        pedido.setCostoEnvio(metodoEnvio.getCosto());
        pedido.setTotal(calcularTotalPedido(subtotal, metodoEnvio));

        return pedidoRepository.save(pedido);
    }

    // Construir y guardar los detalles del pedido
    private List<DetallePedido> guardarDetallesPedido(Pedido pedido, List<CarritoItem> items) {
        List<DetallePedido> detalles = new ArrayList<>();

        for (CarritoItem item : items) {
            DetallePedido detalle = new DetallePedido();

            detalle.setPedido(pedido);
            detalle.setProducto(item.getProducto());
            detalle.setCantidad(item.getCantidad());
            detalle.setPrecioUnitario(obtenerPrecioVigente(item.getProducto()));

            detalles.add(detalle);
        }

        return detallePedidoRepository.saveAll(detalles);
    }
    
    // Descontar el stock de los productos comprados
    private void descontarStock(List<CarritoItem> items) {
        for (CarritoItem item : items) {
            Producto producto = item.getProducto();

            producto.setStock(producto.getStock() - item.getCantidad());

            productoRepository.save(producto);
        }
    }

    // Eliminar los productos del carrito después de registrar el pedido
    private void vaciarCarrito(Carrito carrito, List<CarritoItem> items) {
        carritoItemRepository.deleteAll(items);

        carrito.setFechaActualizacion(LocalDateTime.now());

        carritoRepository.save(carrito);
    }

    // Convertir el detalle del pedido a DTO
    private DetallePedidoDTO convertirDetalleADTO(DetallePedido detalle) {
        BigDecimal subtotal = detalle.getPrecioUnitario()
                .multiply(BigDecimal.valueOf(detalle.getCantidad()));

        return new DetallePedidoDTO(
                detalle.getIdDetalle(),
                detalle.getProducto().getIdProducto(),
                detalle.getProducto().getNombre(),
                detalle.getCantidad(),
                detalle.getPrecioUnitario(),
                subtotal
        );
    }

    // Convertir el pedido y sus detalles a DTO
    private PedidoDTO convertirPedidoADTO(Pedido pedido, List<DetallePedido> detalles) {
        List<DetallePedidoDTO> detallesDTO = new ArrayList<>();

        for (DetallePedido detalle : detalles) {
            detallesDTO.add(convertirDetalleADTO(detalle));
        }

        PedidoDTO dto = new PedidoDTO();

        dto.setIdPedido(pedido.getIdPedido());
        dto.setIdUsuario(pedido.getUsuario().getIdUsuario());
        dto.setEstado(pedido.getEstado().getNombre());

        if (pedido.getDireccionEnvio() != null) {
            dto.setIdDireccion(pedido.getDireccionEnvio().getIdDireccion());
        }

        if (pedido.getMetodoPago() != null) {
            dto.setMetodoPago(pedido.getMetodoPago().getNombre());
        }

        if (pedido.getMetodoEnvio() != null) {
            dto.setMetodoEnvio(pedido.getMetodoEnvio().getNombre());
        }

        dto.setFechaCreacion(pedido.getFechaCreacion());
        dto.setFechaConfirmacion(pedido.getFechaConfirmacion());
        dto.setSubtotal(pedido.getSubtotal());
        dto.setCostoEnvio(pedido.getCostoEnvio());
        dto.setTotal(pedido.getTotal());
        dto.setObservaciones(pedido.getObservaciones());
        dto.setDetalles(detallesDTO);

        return dto;
    }

    // Validar la dirección según el método de envío seleccionado
    private Direccion validarDireccion(Long idDireccion, Long idUsuario, MetodoEnvio metodoEnvio) {

        if ("Retiro en tienda".equalsIgnoreCase(metodoEnvio.getNombre())) {
            return null;
        }

        if (idDireccion == null) {
            throw new IllegalArgumentException(
                    "La dirección es obligatoria para el despacho a domicilio"
            );
        }

        return direccionRepository
                .findByIdDireccionAndUsuario_IdUsuarioAndActivaTrue(
                        idDireccion, idUsuario
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "La dirección seleccionada no es válida"
                        )
                );
    }

    // Validar que el método de pago exista y esté activo
    private MetodoPago validarMetodoPago(Long idMetodoPago) {

        return metodoPagoRepository
                .findByIdMetodoPagoAndActivoTrue(idMetodoPago)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El método de pago seleccionado no es válido"
                        )
                );
    }

    // Validar que el método de envío exista y esté activo
    private MetodoEnvio validarMetodoEnvio(Long idMetodoEnvio) {

        return metodoEnvioRepository
                .findByIdMetodoEnvioAndActivoTrue(idMetodoEnvio)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El método de envío seleccionado no es válido"
                        )
                );
    }

    // Obtener el estado inicial para la creación del pedido
    private Estado obtenerEstadoInicial(String nombreEstado) {

        return estadoRepository
                .findByNombreIgnoreCase(nombreEstado)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "No se encontró el estado inicial del pedido"
                        )
                );
    }
}
