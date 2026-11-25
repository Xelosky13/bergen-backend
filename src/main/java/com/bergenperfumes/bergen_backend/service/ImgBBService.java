
package com.bergenperfumes.bergen_backend.service;

import java.io.IOException;
import java.time.Duration;
import java.util.Base64;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;

import com.bergenperfumes.bergen_backend.dto.imagen.ImagenSubidaDTO;
import com.bergenperfumes.bergen_backend.dto.imagen.ImgBBRespuesta;
import com.bergenperfumes.bergen_backend.exception.ServicioImagenException;

import lombok.extern.slf4j.Slf4j;

// Sube imágenes de productos a ImgBB.
// La clave se lee de la variable de entorno IMGBB_API_KEY y nunca sale del servidor.
@Slf4j
@Service
public class ImgBBService {

    static final String URL_IMGBB = "https://api.imgbb.com/1/upload";

    // Coincide con el límite por defecto de Spring Boot para archivos multipart (1 MB)
    static final long TAMANO_MAXIMO_BYTES = 1024 * 1024;

    private final RestClient restClient;
    private final String apiKey;

    @Autowired
    public ImgBBService(@Value("${IMGBB_API_KEY:}") String apiKey) {
        this(RestClient.builder().requestFactory(crearRequestFactory()), apiKey);
    }

    // Constructor utilizado por las pruebas para simular ImgBB
    ImgBBService(RestClient.Builder builder, String apiKey) {
        this.restClient = builder.baseUrl(URL_IMGBB).build();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    // Subir una imagen y devolver su URL pública
    public ImagenSubidaDTO subirImagen(MultipartFile archivo) {

        byte[] contenido = validarArchivo(archivo);

        if (apiKey.isEmpty()) {
            log.error("IMGBB_API_KEY no está configurada");
            throw new ServicioImagenException(
                    "El servicio de imágenes no está configurado");
        }

        MultiValueMap<String, String> formulario = new LinkedMultiValueMap<>();
        formulario.add("image", Base64.getEncoder().encodeToString(contenido));

        ImgBBRespuesta respuesta;

        try {
            respuesta = restClient.post()
                    .uri(uri -> uri.queryParam("key", apiKey).build())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(formulario)
                    .retrieve()
                    .body(ImgBBRespuesta.class);

        } catch (RestClientResponseException ex) {
            // El cuerpo de error de ImgBB no contiene la clave; la URL sí, por eso no se registra
            log.warn("ImgBB respondió con estado {}: {}",
                    ex.getStatusCode().value(),
                    recortar(ex.getResponseBodyAsString()));

            throw new ServicioImagenException(
                    "ImgBB no pudo procesar la imagen");

        } catch (RestClientException ex) {
            // El mensaje de estas excepciones incluye la URL con la clave: no se registra
            log.warn("No fue posible conectar con ImgBB ({})",
                    ex.getClass().getSimpleName());

            throw new ServicioImagenException(
                    "No fue posible conectar con el servicio de imágenes");
        }

        if (respuesta == null
                || respuesta.data() == null
                || respuesta.data().url() == null
                || respuesta.data().url().isBlank()) {

            log.warn("ImgBB respondió sin URL de imagen");

            throw new ServicioImagenException(
                    "ImgBB no devolvió la URL de la imagen");
        }

        log.info("Imagen subida a ImgBB correctamente");

        return new ImagenSubidaDTO(respuesta.data().url());
    }

    // Validar presencia, tamaño y formato real del archivo
    private byte[] validarArchivo(MultipartFile archivo) {

        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException(
                    "Debes seleccionar una imagen");
        }

        if (archivo.getSize() > TAMANO_MAXIMO_BYTES) {
            throw new IllegalArgumentException(
                    "La imagen no puede superar 1 MB");
        }

        byte[] contenido;

        try {
            contenido = archivo.getBytes();
        } catch (IOException ex) {
            throw new IllegalArgumentException(
                    "No fue posible leer la imagen");
        }

        // Se revisan los primeros bytes: el Content-Type lo decide el navegador y puede falsificarse
        if (!esFormatoPermitido(contenido)) {
            throw new IllegalArgumentException(
                    "Formato no permitido. Usa JPG, PNG o WEBP");
        }

        return contenido;
    }

    static boolean esFormatoPermitido(byte[] b) {

        if (b == null) {
            return false;
        }

        boolean jpg = b.length >= 3
                && (b[0] & 0xFF) == 0xFF
                && (b[1] & 0xFF) == 0xD8
                && (b[2] & 0xFF) == 0xFF;

        boolean png = b.length >= 8
                && (b[0] & 0xFF) == 0x89
                && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A
                && b[6] == 0x1A && b[7] == 0x0A;

        boolean webp = b.length >= 12
                && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';

        return jpg || png || webp;
    }

    private static SimpleClientHttpRequestFactory crearRequestFactory() {

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(30));

        return factory;
    }

    private static String recortar(String texto) {

        if (texto == null) {
            return "";
        }

        return texto.length() > 300 ? texto.substring(0, 300) : texto;
    }
}
