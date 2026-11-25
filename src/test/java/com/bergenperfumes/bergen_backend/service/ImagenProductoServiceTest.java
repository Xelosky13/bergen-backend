
package com.bergenperfumes.bergen_backend.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.bergenperfumes.bergen_backend.dto.ProductoDTO;
import com.bergenperfumes.bergen_backend.dto.imagen.ImagenProductoDTO;
import com.bergenperfumes.bergen_backend.exception.NotFoundException;
import com.bergenperfumes.bergen_backend.model.Imagen;
import com.bergenperfumes.bergen_backend.model.Producto;
import com.bergenperfumes.bergen_backend.repository.ImagenRepository;
import com.bergenperfumes.bergen_backend.repository.ProductoRepository;

@ExtendWith(MockitoExtension.class)
class ImagenProductoServiceTest {

    private static final String URL_IMGBB = "https://i.ibb.co/abc/polo-blue.png";

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private ImagenRepository imagenRepository;

    @Mock
    private ProductoService productoService;

    @InjectMocks
    private ImagenProductoService servicio;

    private Producto producto;

    @BeforeEach
    void configurar() {
        producto = new Producto();
        producto.setIdProducto(1L);
        producto.setNombre("Polo Blue");
    }

    private Imagen imagen(long id, int orden, boolean principal) {
        Imagen imagen = new Imagen();
        imagen.setIdImagen(id);
        imagen.setProducto(producto);
        imagen.setUrl("/imagenes/" + id + ".webp");
        imagen.setOrden(orden);
        imagen.setPrincipal(principal);
        return imagen;
    }

    @Test
    void asignarImagenPrincipal_reemplazaLaPrincipalAnterior() {

        Imagen anterior = imagen(10L, 0, true);
        Imagen secundaria = imagen(11L, 3, false);

        ProductoDTO esperado = new ProductoDTO();
        esperado.setIdProducto(1L);
        esperado.setImagenPrincipal(URL_IMGBB);

        when(productoRepository.findById(1L)).thenReturn(Optional.of(producto));
        when(imagenRepository.findByProducto_IdProductoOrderByOrdenAsc(1L))
                .thenReturn(new ArrayList<>(List.of(anterior, secundaria)));
        when(productoService.buscarPorId(1L)).thenReturn(esperado);

        ProductoDTO resultado = servicio.asignarImagenPrincipal(
                1L, new ImagenProductoDTO(URL_IMGBB, null));

        ArgumentCaptor<Imagen> captor = ArgumentCaptor.forClass(Imagen.class);
        verify(imagenRepository).save(captor.capture());

        Imagen nueva = captor.getValue();

        assertThat(nueva.getUrl()).isEqualTo(URL_IMGBB);
        assertThat(nueva.getPrincipal()).isTrue();
        assertThat(nueva.getOrden()).isEqualTo(4);
        assertThat(nueva.getProducto()).isSameAs(producto);
        assertThat(nueva.getTextoAlternativo()).isEqualTo("Polo Blue");

        assertThat(anterior.getPrincipal()).isFalse();
        assertThat(secundaria.getPrincipal()).isFalse();
        verify(imagenRepository).saveAll(List.of(anterior, secundaria));

        assertThat(resultado.getImagenPrincipal()).isEqualTo(URL_IMGBB);
    }

    @Test
    void asignarImagenPrincipal_productoSinImagenes_usaOrdenCero() {

        when(productoRepository.findById(1L)).thenReturn(Optional.of(producto));
        when(imagenRepository.findByProducto_IdProductoOrderByOrdenAsc(1L))
                .thenReturn(new ArrayList<>());

        servicio.asignarImagenPrincipal(
                1L, new ImagenProductoDTO(URL_IMGBB, "Frasco de Polo Blue"));

        ArgumentCaptor<Imagen> captor = ArgumentCaptor.forClass(Imagen.class);
        verify(imagenRepository).save(captor.capture());

        assertThat(captor.getValue().getOrden()).isZero();
        assertThat(captor.getValue().getTextoAlternativo())
                .isEqualTo("Frasco de Polo Blue");
    }

    @Test
    void asignarImagenPrincipal_urlExterna_seRechaza() {

        assertThatThrownBy(() -> servicio.asignarImagenPrincipal(
                1L, new ImagenProductoDTO("https://otro-sitio.com/a.png", null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ImgBB");

        assertThatThrownBy(() -> servicio.asignarImagenPrincipal(
                1L, new ImagenProductoDTO("http://i.ibb.co/abc/a.png", null)))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> servicio.asignarImagenPrincipal(
                1L, new ImagenProductoDTO("https://i.ibb.co.evil.com/a.png", null)))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(productoRepository, imagenRepository);
    }

    @Test
    void asignarImagenPrincipal_urlVacia_seRechaza() {

        assertThatThrownBy(() -> servicio.asignarImagenPrincipal(
                1L, new ImagenProductoDTO("  ", null)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void asignarImagenPrincipal_productoInexistente_lanzaNotFound() {

        when(productoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.asignarImagenPrincipal(
                99L, new ImagenProductoDTO(URL_IMGBB, null)))
                .isInstanceOf(NotFoundException.class);

        verify(imagenRepository, never()).save(any());
        verify(imagenRepository, never()).saveAll(anyList());
    }
}
