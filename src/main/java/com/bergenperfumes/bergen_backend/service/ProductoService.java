
package com.bergenperfumes.bergen_backend.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bergenperfumes.bergen_backend.dto.ProductoDTO;
import com.bergenperfumes.bergen_backend.model.Categoria;
import com.bergenperfumes.bergen_backend.model.Marca;
import com.bergenperfumes.bergen_backend.model.Producto;
import com.bergenperfumes.bergen_backend.repository.CategoriaRepository;
import com.bergenperfumes.bergen_backend.repository.ImagenRepository;
import com.bergenperfumes.bergen_backend.repository.MarcaRepository;
import com.bergenperfumes.bergen_backend.repository.ProductoRepository;
import com.bergenperfumes.bergen_backend.model.Imagen;

import java.util.Map;

import com.bergenperfumes.bergen_backend.exception.NotFoundException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductoService {

        private final ProductoRepository productoRepository;
        private final CategoriaRepository categoriaRepository;
        private final MarcaRepository marcaRepository;
        private final ImagenRepository imagenRepository;

        
        @Transactional(readOnly = true)
        public List<ProductoDTO> listarProductos() {
        log.info("Consultando productos activos");

        List<Producto> productos = productoRepository.findByActivoTrue();

        if (productos.isEmpty()) {
                return List.of();
        }

        // Obtener los IDs de todos los productos
        List<Long> idsProductos = productos.stream()
                .map(Producto::getIdProducto)
                .toList();

        // Obtener todas las imágenes principales en una sola consulta
        List<Imagen> imagenes = imagenRepository
                .findByPrincipalTrueAndProducto_IdProductoIn(idsProductos);

        // Relacionar cada ID de producto con la URL de su imagen
        Map<Long, String> imagenesPorProducto = imagenes.stream()
                .collect(Collectors.toMap(
                        imagen -> imagen.getProducto().getIdProducto(),
                        Imagen::getUrl,
                        (primera, segunda) -> primera
                ));

        // Convertir los productos a DTO e incorporar su imagen
        return productos.stream()
                .map(producto -> {
                        ProductoDTO dto = convertirADTO(producto);

                        dto.setImagenPrincipal(
                                imagenesPorProducto.get(producto.getIdProducto())
                        );

                        return dto;
                })
                .toList();
        }

        // Buscar producto por ID
        @Transactional(readOnly = true)
        public ProductoDTO buscarPorId(Long id) {
                log.info("Buscando producto con ID: {}", id);

                Producto producto = productoRepository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Producto no encontrado: " + id));

                return convertirADTOConImagen(producto);
        }

    // Listar productos destacados
        @Transactional(readOnly = true)
        public List<ProductoDTO> listarDestacados() {
                log.info("Consultando productos destacados");

                return productoRepository.findByDestacadoTrueAndActivoTrue()
                        .stream()
                        .map(this::convertirADTO)
                        .toList();
        }

        // Listar productos por categoría
        @Transactional(readOnly = true)
        public List<ProductoDTO> listarPorCategoria(Long idCategoria) {
                log.info("Consultando productos de categoría: {}", idCategoria);

                return productoRepository
                        .findByCategoria_IdCategoriaAndActivoTrue(idCategoria)
                        .stream()
                        .map(this::convertirADTO)
                        .toList();
        }

    // Listar productos por marca
        @Transactional(readOnly = true)
        public List<ProductoDTO> listarPorMarca(Long idMarca) {
                log.info("Consultando productos de marca: {}", idMarca);

                return productoRepository
                        .findByMarca_IdMarcaAndActivoTrue(idMarca)
                        .stream()
                        .map(this::convertirADTO)
                        .toList();
        }

        // Crear producto
        @Transactional
        public ProductoDTO crearProducto(ProductoDTO dto) {
                log.info("Creando producto: {}", dto.getNombre());

                validarProducto(dto);

                Producto producto = new Producto();
                asignarDatos(producto, dto);

                Producto guardado = productoRepository.save(producto);

                log.info("Producto creado con ID: {}", guardado.getIdProducto());

                return convertirADTOConImagen(guardado);
        }

        // Actualizar producto
        @Transactional
        public ProductoDTO actualizarProducto(Long id, ProductoDTO dto) {
                log.info("Actualizando producto con ID: {}", id);

                Producto producto = productoRepository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Producto no encontrado: " + id));

                validarProducto(dto);
                asignarDatos(producto, dto);

                Producto actualizado = productoRepository.save(producto);

                log.info("Producto actualizado con ID: {}", id);

                return convertirADTOConImagen(actualizado);
        }

        // Eliminación lógica
        @Transactional
        public void eliminarProducto(Long id) {
                log.info("Desactivando producto con ID: {}", id);

                Producto producto = productoRepository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Producto no encontrado: " + id));

                producto.setActivo(false);
                productoRepository.save(producto);

                log.info("Producto desactivado con ID: {}", id);
        }

        // Validaciones de negocio
        private void validarProducto(ProductoDTO dto) {

                if (dto == null) {
                throw new IllegalArgumentException(
                        "Los datos del producto son obligatorios");
                }

                if (dto.getNombre() == null ||
                        dto.getNombre().isBlank()) {
                throw new IllegalArgumentException(
                        "El nombre del producto es obligatorio");
                }

                if (dto.getPrecio() == null ||
                        dto.getPrecio().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException(
                        "El precio debe ser mayor o igual a cero");
                }

                if (dto.getStock() == null || dto.getStock() < 0) {
                throw new IllegalArgumentException(
                        "El stock no puede ser negativo");
                }

                if (dto.getPrecioOferta() != null &&
                        (dto.getPrecioOferta().compareTo(BigDecimal.ZERO) < 0 ||
                        dto.getPrecioOferta().compareTo(dto.getPrecio()) > 0)) {
                throw new IllegalArgumentException(
                        "El precio de oferta debe estar entre cero y el precio normal");
                }

                if (dto.getVolumenMl() != null && dto.getVolumenMl() <= 0) {
                throw new IllegalArgumentException(
                        "El volumen debe ser mayor que cero");
                }

                if (dto.getIdCategoria() == null || dto.getIdMarca() == null) {
                throw new IllegalArgumentException(
                        "La categoría y la marca son obligatorias");
                }
        }

        // Asignar datos del DTO a la entidad
        private void asignarDatos(Producto producto, ProductoDTO dto) {

                Categoria categoria = categoriaRepository
                .findById(dto.getIdCategoria())
                .orElseThrow(() ->
                        new NotFoundException(
                                "Categoría no encontrada: " + dto.getIdCategoria()));

                Marca marca = marcaRepository
                .findById(dto.getIdMarca())
                .orElseThrow(() ->
                        new NotFoundException(
                                "Marca no encontrada: " + dto.getIdMarca()));

                producto.setCategoria(categoria);
                producto.setMarca(marca);
                producto.setNombre(dto.getNombre().trim());
                producto.setDescripcion(dto.getDescripcion());
                producto.setPrecio(dto.getPrecio());
                producto.setPrecioOferta(dto.getPrecioOferta());
                producto.setStock(dto.getStock());
                producto.setVolumenMl(dto.getVolumenMl());

                producto.setDestacado(
                        dto.getDestacado() != null ? dto.getDestacado() : false);

                producto.setActivo(
                        dto.getActivo() != null ? dto.getActivo() : true);
        }

        // Convertir entidad Producto a ProductoDTO
        private ProductoDTO convertirADTO(Producto producto) {

                ProductoDTO dto = new ProductoDTO();

                dto.setIdProducto(producto.getIdProducto());

                dto.setIdCategoria(producto.getCategoria().getIdCategoria());
                dto.setNombreCategoria(producto.getCategoria().getNombre());

                dto.setIdMarca(producto.getMarca().getIdMarca());
                dto.setNombreMarca(producto.getMarca().getNombre());

                dto.setNombre(producto.getNombre());
                dto.setDescripcion(producto.getDescripcion());

                dto.setPrecio(producto.getPrecio());
                dto.setPrecioOferta(producto.getPrecioOferta());

                dto.setStock(producto.getStock());
                dto.setVolumenMl(producto.getVolumenMl());

                dto.setDestacado(producto.getDestacado());
                dto.setActivo(producto.getActivo());

                dto.setFechaCreacion(producto.getFechaCreacion());

                return dto;
        }


        private ProductoDTO convertirADTOConImagen(Producto producto) {

        ProductoDTO dto = convertirADTO(producto);

        String imagenPrincipal = imagenRepository
                .findFirstByProducto_IdProductoAndPrincipalTrueOrderByOrdenAsc(
                        producto.getIdProducto()
                )
                .map(Imagen::getUrl)
                .orElse(null);

        dto.setImagenPrincipal(imagenPrincipal);

        return dto;
        }

}
