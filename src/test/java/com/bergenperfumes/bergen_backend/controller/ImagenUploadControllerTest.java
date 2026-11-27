
package com.bergenperfumes.bergen_backend.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.bergenperfumes.bergen_backend.dto.ProductoDTO;
import com.bergenperfumes.bergen_backend.dto.imagen.ImagenSubidaDTO;
import com.bergenperfumes.bergen_backend.exception.GlobalExceptionHandler;
import com.bergenperfumes.bergen_backend.exception.NotFoundException;
import com.bergenperfumes.bergen_backend.exception.ServicioImagenException;
import com.bergenperfumes.bergen_backend.service.ImagenProductoService;
import com.bergenperfumes.bergen_backend.service.ImgBBService;

@ExtendWith(MockitoExtension.class)
class ImagenUploadControllerTest {

    private static final String URL_IMGBB = "https://i.ibb.co/abc/polo-blue.png";

    @Mock
    private ImgBBService imgBBService;

    @Mock
    private ImagenProductoService imagenProductoService;

    @InjectMocks
    private ImagenUploadController controller;

    private MockMvc mockMvc;

    private final MockMultipartFile archivo = new MockMultipartFile(
            "imagen", "polo-blue.png", "image/png", new byte[] {1, 2, 3});

    @BeforeEach
    void configurar() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void subirImagen_devuelveUrl() throws Exception {

        when(imgBBService.subirImagen(any()))
                .thenReturn(new ImagenSubidaDTO(URL_IMGBB));

        mockMvc.perform(multipart("/api/v2/productos/imagenes/upload").file(archivo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value(URL_IMGBB));
    }

    @Test
    void subirImagen_archivoInvalido_devuelve400() throws Exception {

        when(imgBBService.subirImagen(any()))
                .thenThrow(new IllegalArgumentException(
                        "Formato no permitido. Usa JPG, PNG o WEBP"));

        mockMvc.perform(multipart("/api/v2/productos/imagenes/upload").file(archivo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje")
                        .value("Formato no permitido. Usa JPG, PNG o WEBP"));
    }

    @Test
    void subirImagen_sinArchivo_devuelve400() throws Exception {

        mockMvc.perform(multipart("/api/v2/productos/imagenes/upload"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Debes seleccionar una imagen"));

        verifyNoInteractions(imgBBService);
    }

    @Test
    void subirImagen_errorDeImgBB_devuelve502() throws Exception {

        when(imgBBService.subirImagen(any()))
                .thenThrow(new ServicioImagenException("ImgBB no pudo procesar la imagen"));

        mockMvc.perform(multipart("/api/v2/productos/imagenes/upload").file(archivo))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.mensaje").value("ImgBB no pudo procesar la imagen"));
    }

    @Test
    void asignarImagenPrincipal_devuelveProductoActualizado() throws Exception {

        ProductoDTO producto = new ProductoDTO();
        producto.setIdProducto(1L);
        producto.setNombre("Polo Blue");
        producto.setImagenPrincipal(URL_IMGBB);

        when(imagenProductoService.asignarImagenPrincipal(eq(1L), any()))
                .thenReturn(producto);

        mockMvc.perform(post("/api/v2/productos/1/imagen-principal")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"" + URL_IMGBB + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idProducto").value(1))
                .andExpect(jsonPath("$.imagenPrincipal").value(URL_IMGBB));
    }

    @Test
    void asignarImagenPrincipal_urlVacia_devuelve400() throws Exception {

        mockMvc.perform(post("/api/v2/productos/1/imagen-principal")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La URL de la imagen es obligatoria"));

        verifyNoInteractions(imagenProductoService);
    }

    @Test
    void asignarImagenPrincipal_productoInexistente_devuelve404() throws Exception {

        when(imagenProductoService.asignarImagenPrincipal(eq(99L), any()))
                .thenThrow(new NotFoundException("Producto no encontrado: 99"));

        mockMvc.perform(post("/api/v2/productos/99/imagen-principal")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"" + URL_IMGBB + "\"}"))
                .andExpect(status().isNotFound());
    }
}
