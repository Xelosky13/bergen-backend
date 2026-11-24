
package com.bergenperfumes.bergen_backend.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bergenperfumes.bergen_backend.dto.CarritoDTO;
import com.bergenperfumes.bergen_backend.dto.CarritoItemDTO;
import com.bergenperfumes.bergen_backend.exception.NotFoundException;
import com.bergenperfumes.bergen_backend.model.Carrito;
import com.bergenperfumes.bergen_backend.model.CarritoItem;
import com.bergenperfumes.bergen_backend.model.Imagen;
import com.bergenperfumes.bergen_backend.model.Producto;
import com.bergenperfumes.bergen_backend.model.Usuario;
import com.bergenperfumes.bergen_backend.repository.CarritoItemRepository;
import com.bergenperfumes.bergen_backend.repository.CarritoRepository;
import com.bergenperfumes.bergen_backend.repository.ImagenRepository;
import com.bergenperfumes.bergen_backend.repository.ProductoRepository;
import com.bergenperfumes.bergen_backend.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class CarritoService {

    private final CarritoRepository carritoRepository;
    private final CarritoItemRepository carritoItemRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ImagenRepository imagenRepository;

    // Consultar carrito
    @Transactional(readOnly = true)
    public CarritoDTO obtenerCarrito(Long idUsuario) {
        log.info("Consultando carrito del usuario: {}", idUsuario);

        Carrito carrito = carritoRepository
                .findByUsuario_IdUsuario(idUsuario)
                .orElse(null);

        if (carrito == null) {
            return new CarritoDTO(
                    null,
                    List.of(),
                    0,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO
            );
        }

        return convertirADTO(carrito);
    }

    // Agregar producto
    
    @Transactional
    public CarritoDTO agregarProducto(
            Long idUsuario,
            Long idProducto,
            Integer cantidad
    ) {
        long inicio = System.nanoTime();

        log.info("Agregando producto {} al carrito", idProducto);

        validarCantidad(cantidad);

        Producto producto = buscarProductoDisponible(idProducto);

        long despuesProducto = System.nanoTime();

        Carrito carrito = obtenerOCrearCarrito(idUsuario);

        long despuesCarrito = System.nanoTime();

        List<CarritoItem> items = new java.util.ArrayList<>(
                carritoItemRepository.findByCarrito_IdCarrito(
                        carrito.getIdCarrito()
                )
        );

        CarritoItem item = items.stream()
                .filter(actual ->
                        actual.getProducto()
                                .getIdProducto()
                                .equals(idProducto)
                )
                .findFirst()
                .orElse(null);

        int cantidadActual = item != null
                ? item.getCantidad()
                : 0;

        long cantidadFinal = (long) cantidadActual + cantidad;

        validarStock(producto, cantidadFinal);

        if (item == null) {
            item = new CarritoItem();
            item.setCarrito(carrito);
            item.setProducto(producto);
            items.add(item);
        }

        item.setCantidad((int) cantidadFinal);

        carritoItemRepository.save(item);

        actualizarFecha(carrito);

        long despuesGuardado = System.nanoTime();

        CarritoDTO resultado = convertirADTO(carrito, items);

        long fin = System.nanoTime();

        log.info(
                "RENDIMIENTO AGREGAR | " +
                "Buscar producto: {} ms | " +
                "Buscar carrito: {} ms | " +
                "Consultar items y guardar: {} ms | " +
                "Construir DTO: {} ms | " +
                "TOTAL SERVICIO: {} ms",
                (despuesProducto - inicio) / 1_000_000,
                (despuesCarrito - despuesProducto) / 1_000_000,
                (despuesGuardado - despuesCarrito) / 1_000_000,
                (fin - despuesGuardado) / 1_000_000,
                (fin - inicio) / 1_000_000
        );

        return resultado;
    }

    
    @Transactional
    public CarritoDTO cambiarCantidad(
            Long idUsuario,
            Long idProducto,
            Integer cantidad
    ) {
        long inicio = System.nanoTime();

        log.info("Modificando cantidad del producto {}", idProducto);

        validarCantidad(cantidad);

        Carrito carrito = buscarCarrito(idUsuario);

        long despuesCarrito = System.nanoTime();

        List<CarritoItem> items = carritoItemRepository
                .findByCarrito_IdCarrito(carrito.getIdCarrito());

        CarritoItem item = buscarItemEnLista(items, idProducto);

        Producto producto = item.getProducto();

        if (!Boolean.TRUE.equals(producto.getActivo())) {
            throw new IllegalArgumentException(
                    "El producto no está disponible"
            );
        }

        long despuesConsultas = System.nanoTime();

        validarStock(producto, cantidad);

        item.setCantidad(cantidad);

        carritoItemRepository.save(item);

        actualizarFecha(carrito);

        long despuesGuardado = System.nanoTime();

        CarritoDTO resultado = convertirADTO(carrito, items);

        long fin = System.nanoTime();

        log.info(
                "RENDIMIENTO CARRITO OPTIMIZADO | " +
                "Buscar carrito: {} ms | " +
                "Consultar items: {} ms | " +
                "Guardar: {} ms | " +
                "Construir DTO: {} ms | " +
                "TOTAL SERVICIO: {} ms",
                (despuesCarrito - inicio) / 1_000_000,
                (despuesConsultas - despuesCarrito) / 1_000_000,
                (despuesGuardado - despuesConsultas) / 1_000_000,
                (fin - despuesGuardado) / 1_000_000,
                (fin - inicio) / 1_000_000
        );

        return resultado;
    }


    // Eliminar producto
    @Transactional
    public CarritoDTO eliminarProducto(
            Long idUsuario,
            Long idProducto
    ) {
        log.info("Eliminando producto {} del carrito", idProducto);

        Carrito carrito = buscarCarrito(idUsuario);

        CarritoItem item = buscarItem(
                carrito.getIdCarrito(),
                idProducto
        );

        carritoItemRepository.delete(item);
        carritoItemRepository.flush();

        actualizarFecha(carrito);

        return convertirADTO(carrito);
    }

    // Vaciar carrito
    @Transactional
    public CarritoDTO vaciarCarrito(Long idUsuario) {
        log.info("Vaciando carrito del usuario: {}", idUsuario);

        Carrito carrito = buscarCarrito(idUsuario);

        List<CarritoItem> items = carritoItemRepository
                .findByCarrito_IdCarrito(carrito.getIdCarrito());

        carritoItemRepository.deleteAll(items);
        carritoItemRepository.flush();

        actualizarFecha(carrito);

        return convertirADTO(carrito);
    }

    // Buscar o crear carrito
    private Carrito obtenerOCrearCarrito(Long idUsuario) {

        return carritoRepository
                .findByUsuario_IdUsuario(idUsuario)
                .orElseGet(() -> {

                    Usuario usuario = usuarioRepository
                            .findById(idUsuario)
                            .orElseThrow(() ->
                                    new NotFoundException(
                                            "Usuario no encontrado: " + idUsuario
                                    )
                            );

                    Carrito carrito = new Carrito();
                    carrito.setUsuario(usuario);

                    return carritoRepository.save(carrito);
                });
    }

    // Buscar carrito existente
    private Carrito buscarCarrito(Long idUsuario) {

        return carritoRepository
                .findByUsuario_IdUsuario(idUsuario)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Carrito no encontrado para el usuario: "
                                        + idUsuario
                        )
                );
    }

    // Buscar producto activo y disponible
    private Producto buscarProductoDisponible(Long idProducto) {

        Producto producto = productoRepository
                .findById(idProducto)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Producto no encontrado: " + idProducto
                        )
                );

        if (!Boolean.TRUE.equals(producto.getActivo())) {
            throw new IllegalArgumentException(
                    "El producto no está disponible"
            );
        }

        return producto;
    }

    // Buscar ítem
    private CarritoItem buscarItem(
            Long idCarrito,
            Long idProducto
    ) {

        return carritoItemRepository
                .findByCarrito_IdCarritoAndProducto_IdProducto(
                        idCarrito,
                        idProducto
                )
                .orElseThrow(() ->
                        new NotFoundException(
                                "El producto no existe en el carrito: "
                                        + idProducto
                        )
                );
    }


    private CarritoItem buscarItemEnLista(
            List<CarritoItem> items,
            Long idProducto
    ) {
        return items.stream()
                .filter(item ->
                        item.getProducto()
                                .getIdProducto()
                                .equals(idProducto)
                )
                .findFirst()
                .orElseThrow(() ->
                        new NotFoundException(
                                "El producto no existe en el carrito: "
                                        + idProducto
                        )
                );
    }

    // Validaciones de negocio
    private void validarCantidad(Integer cantidad) {

        if (cantidad == null || cantidad < 1) {
            throw new IllegalArgumentException(
                    "La cantidad debe ser mayor a cero"
            );
        }
    }

    private void validarStock(
            Producto producto,
            long cantidad
    ) {

        if (producto.getStock() == null
                || cantidad > producto.getStock()) {

            throw new IllegalArgumentException(
                    "Stock insuficiente para el producto: "
                            + producto.getNombre()
            );
        }
    }

    // Actualizar fecha del carrito
    private void actualizarFecha(Carrito carrito) {

        carrito.setFechaActualizacion(LocalDateTime.now());

        carritoRepository.save(carrito);
    }

    // Convertir carrito a DTO
    private CarritoDTO convertirADTO(Carrito carrito) {

        long inicio = System.nanoTime();

        List<CarritoItem> items = carritoItemRepository
                .findByCarrito_IdCarrito(carrito.getIdCarrito());

        long despuesItems = System.nanoTime();

        List<CarritoItemDTO> itemsDTO = items.stream()
                .map(this::convertirItemADTO)
                .toList();

        long despuesConversion = System.nanoTime();

        int cantidadTotal = itemsDTO.stream()
                .mapToInt(CarritoItemDTO::getCantidad)
                .sum();

        BigDecimal subtotal = itemsDTO.stream()
                .map(CarritoItemDTO::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long fin = System.nanoTime();

        log.info(
                "RENDIMIENTO DTO | Cantidad items: {} | " +
                "Consultar items: {} ms | " +
                "Convertir items e imágenes: {} ms | " +
                "Calcular totales: {} ms | " +
                "TOTAL DTO: {} ms",
                items.size(),
                (despuesItems - inicio) / 1_000_000,
                (despuesConversion - despuesItems) / 1_000_000,
                (fin - despuesConversion) / 1_000_000,
                (fin - inicio) / 1_000_000
        );

        return new CarritoDTO(
                carrito.getIdCarrito(),
                itemsDTO,
                cantidadTotal,
                subtotal,
                subtotal
        );
    }


    private CarritoDTO convertirADTO(
            Carrito carrito,
            List<CarritoItem> items
    ) {
        long inicio = System.nanoTime();

        List<CarritoItemDTO> itemsDTO = items.stream()
                .map(this::convertirItemADTO)
                .toList();

        long despuesConversion = System.nanoTime();

        int cantidadTotal = itemsDTO.stream()
                .mapToInt(CarritoItemDTO::getCantidad)
                .sum();

        BigDecimal subtotal = itemsDTO.stream()
                .map(CarritoItemDTO::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long fin = System.nanoTime();

        log.info(
                "RENDIMIENTO DTO OPTIMIZADO | Cantidad items: {} | " +
                "Convertir items e imágenes: {} ms | " +
                "Calcular totales: {} ms | " +
                "TOTAL DTO: {} ms",
                items.size(),
                (despuesConversion - inicio) / 1_000_000,
                (fin - despuesConversion) / 1_000_000,
                (fin - inicio) / 1_000_000
        );

        return new CarritoDTO(
                carrito.getIdCarrito(),
                itemsDTO,
                cantidadTotal,
                subtotal,
                subtotal
        );
    }


    // Convertir ítem a DTO
    private CarritoItemDTO convertirItemADTO(CarritoItem item) {

        Producto producto = item.getProducto();

        BigDecimal precio = producto.getPrecioOferta() != null
                ? producto.getPrecioOferta()
                : producto.getPrecio();

        BigDecimal precioAnterior = producto.getPrecioOferta() != null
                ? producto.getPrecio()
                : null;

        BigDecimal subtotal = precio.multiply(
                BigDecimal.valueOf(item.getCantidad())
        );

        String imagen = imagenRepository
                .findFirstByProducto_IdProductoAndPrincipalTrueOrderByOrdenAsc(
                        producto.getIdProducto()
                )
                .map(Imagen::getUrl)
                .orElse(null);

        return new CarritoItemDTO(
                producto.getIdProducto(),
                producto.getNombre(),
                producto.getMarca().getNombre(),
                imagen,
                precio,
                precioAnterior,
                producto.getStock(),
                item.getCantidad(),
                subtotal
        );
    }
}
