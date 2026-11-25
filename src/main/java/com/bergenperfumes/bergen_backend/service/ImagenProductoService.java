
package com.bergenperfumes.bergen_backend.service;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bergenperfumes.bergen_backend.dto.ProductoDTO;
import com.bergenperfumes.bergen_backend.dto.imagen.ImagenProductoDTO;
import com.bergenperfumes.bergen_backend.exception.NotFoundException;
import com.bergenperfumes.bergen_backend.model.Imagen;
import com.bergenperfumes.bergen_backend.model.Producto;
import com.bergenperfumes.bergen_backend.repository.ImagenRepository;
import com.bergenperfumes.bergen_backend.repository.ProductoRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// Asocia una imagen alojada en ImgBB como imagen principal de un producto.
// Reutiliza la tabla "imagen" existente sin modificar ProductoService.
@Slf4j
@Service
@RequiredArgsConstructor
public class ImagenProductoService {

    // Dominios desde los que ImgBB sirve las imágenes
    static final Set<String> HOSTS_PERMITIDOS = Set.of(
            "i.ibb.co",
            "i.ibb.co.com"
    );

    private final ProductoRepository productoRepository;
    private final ImagenRepository imagenRepository;
    private final ProductoService productoService;

    @Transactional
    public ProductoDTO asignarImagenPrincipal(Long idProducto, ImagenProductoDTO dto) {

        log.info("Asignando imagen principal al producto con ID: {}", idProducto);

        if (dto == null || dto.getUrl() == null || dto.getUrl().isBlank()) {
            throw new IllegalArgumentException(
                    "La URL de la imagen es obligatoria");
        }

        String url = dto.getUrl().trim();
        validarUrlImgBB(url);

        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() ->
                        new NotFoundException(
                                "Producto no encontrado: " + idProducto));

        List<Imagen> existentes = imagenRepository
                .findByProducto_IdProductoOrderByOrdenAsc(idProducto);

        // Solo puede existir una imagen principal por producto
        existentes.forEach(imagen -> imagen.setPrincipal(false));

        int siguienteOrden = existentes.stream()
                .mapToInt(imagen -> imagen.getOrden() == null ? 0 : imagen.getOrden())
                .max()
                .orElse(-1) + 1;

        Imagen nueva = new Imagen();
        nueva.setProducto(producto);
        nueva.setUrl(url);
        nueva.setTextoAlternativo(textoAlternativo(dto, producto));
        nueva.setOrden(siguienteOrden);
        nueva.setPrincipal(true);

        imagenRepository.saveAll(existentes);
        imagenRepository.save(nueva);

        log.info("Imagen principal asignada al producto con ID: {}", idProducto);

        return productoService.buscarPorId(idProducto);
    }

    static void validarUrlImgBB(String url) {

        try {
            URI uri = new URI(url);

            String host = uri.getHost() == null
                    ? ""
                    : uri.getHost().toLowerCase(Locale.ROOT);

            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || !HOSTS_PERMITIDOS.contains(host)) {
                throw new IllegalArgumentException(
                        "La URL debe corresponder a una imagen alojada en ImgBB");
            }

        } catch (URISyntaxException ex) {
            throw new IllegalArgumentException(
                    "La URL de la imagen no es válida");
        }
    }

    private static String textoAlternativo(ImagenProductoDTO dto, Producto producto) {

        if (dto.getTextoAlternativo() != null && !dto.getTextoAlternativo().isBlank()) {
            return dto.getTextoAlternativo().trim();
        }

        String nombre = producto.getNombre();

        return nombre != null && nombre.length() > 255
                ? nombre.substring(0, 255)
                : nombre;
    }
}
