
package com.bergenperfumes.bergen_backend.service;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.bergenperfumes.bergen_backend.dto.imagen.ImagenSubidaDTO;
import com.bergenperfumes.bergen_backend.exception.ServicioImagenException;

class ImgBBServiceTest {

    private static final String CLAVE = "clave-de-prueba-123";

    private static final byte[] PNG = {
            (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0
    };

    private static final byte[] JPG = {
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0
    };

    private static final byte[] WEBP = {
            'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P', 0, 0
    };

    private MockRestServiceServer servidor;
    private ImgBBService servicio;

    @BeforeEach
    void configurar() {

        RestClient.Builder builder = RestClient.builder();

        servidor = MockRestServiceServer.bindTo(builder).build();
        servicio = new ImgBBService(builder, CLAVE);
    }

    private MockMultipartFile archivo(byte[] contenido, String tipo) {
        return new MockMultipartFile("imagen", "perfume", tipo, contenido);
    }

    @Test
    void subirImagen_archivoValido_devuelveUrlDeImgBB() {

        servidor.expect(requestTo(startsWith(ImgBBService.URL_IMGBB)))
                .andExpect(method(HttpMethod.POST))
                .andExpect(queryParam("key", CLAVE))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_FORM_URLENCODED))
                .andRespond(withSuccess(
                        """
                        {"data":{"id":"abc","url":"https://i.ibb.co/abc/perfume.png",
                        "display_url":"https://i.ibb.co/abc/perfume.png",
                        "delete_url":"https://ibb.co/abc/borrar"},
                        "success":true,"status":200}
                        """,
                        MediaType.APPLICATION_JSON));

        ImagenSubidaDTO resultado = servicio.subirImagen(archivo(PNG, "image/png"));

        assertThat(resultado.getUrl())
                .isEqualTo("https://i.ibb.co/abc/perfume.png");

        servidor.verify();
    }

    @Test
    void esFormatoPermitido_aceptaJpgPngYWebp() {

        assertThat(ImgBBService.esFormatoPermitido(PNG)).isTrue();
        assertThat(ImgBBService.esFormatoPermitido(JPG)).isTrue();
        assertThat(ImgBBService.esFormatoPermitido(WEBP)).isTrue();
    }

    @Test
    void subirImagen_formatoNoPermitido_lanzaError() {

        // Un texto renombrado como .png debe rechazarse aunque declare image/png
        MockMultipartFile falso = archivo("no soy una imagen".getBytes(), "image/png");

        assertThatThrownBy(() -> servicio.subirImagen(falso))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Formato no permitido");
    }

    @Test
    void subirImagen_gifNoPermitido_lanzaError() {

        MockMultipartFile gif = archivo("GIF89a....".getBytes(), "image/gif");

        assertThatThrownBy(() -> servicio.subirImagen(gif))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Formato no permitido");
    }

    @Test
    void subirImagen_archivoDemasiadoGrande_lanzaError() {

        byte[] grande = new byte[(int) ImgBBService.TAMANO_MAXIMO_BYTES + 1];
        System.arraycopy(PNG, 0, grande, 0, PNG.length);

        assertThatThrownBy(() -> servicio.subirImagen(archivo(grande, "image/png")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("1 MB");
    }

    @Test
    void subirImagen_archivoVacio_lanzaError() {

        assertThatThrownBy(() -> servicio.subirImagen(archivo(new byte[0], "image/png")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Debes seleccionar una imagen");

        assertThatThrownBy(() -> servicio.subirImagen(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void subirImagen_sinClaveConfigurada_lanzaErrorDeServicio() {

        ImgBBService sinClave = new ImgBBService(RestClient.builder(), "  ");

        assertThatThrownBy(() -> sinClave.subirImagen(archivo(PNG, "image/png")))
                .isInstanceOf(ServicioImagenException.class)
                .hasMessageContaining("no está configurado");
    }

    @Test
    void subirImagen_imgBBRespondeError_lanzaErrorSinExponerClave() {

        servidor.expect(requestTo(startsWith(ImgBBService.URL_IMGBB)))
                .andRespond(withBadRequest()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status_code\":400,\"error\":{\"message\":\"Invalid API v1 key.\"}}"));

        assertThatThrownBy(() -> servicio.subirImagen(archivo(PNG, "image/png")))
                .isInstanceOf(ServicioImagenException.class)
                .hasMessageNotContaining(CLAVE)
                .hasNoCause();
    }

    @Test
    void subirImagen_falloDeConexion_lanzaErrorSinExponerClave() {

        servidor.expect(requestTo(startsWith(ImgBBService.URL_IMGBB)))
                .andRespond(withException(new IOException("timeout")));

        assertThatThrownBy(() -> servicio.subirImagen(archivo(JPG, "image/jpeg")))
                .isInstanceOf(ServicioImagenException.class)
                .hasMessageNotContaining(CLAVE)
                .hasNoCause();
    }

    @Test
    void subirImagen_respuestaSinUrl_lanzaError() {

        servidor.expect(requestTo(startsWith(ImgBBService.URL_IMGBB)))
                .andRespond(withSuccess(
                        "{\"data\":{},\"success\":true,\"status\":200}",
                        MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> servicio.subirImagen(archivo(WEBP, "image/webp")))
                .isInstanceOf(ServicioImagenException.class)
                .hasMessageContaining("no devolvió la URL");
    }
}
