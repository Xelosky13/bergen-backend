
package com.bergenperfumes.bergen_backend.controller;

import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import com.bergenperfumes.bergen_backend.dto.ProductoDTO;
import com.bergenperfumes.bergen_backend.dto.imagen.ImagenProductoDTO;
import com.bergenperfumes.bergen_backend.dto.imagen.ImagenSubidaDTO;
import com.bergenperfumes.bergen_backend.exception.ErrorResponse;
import com.bergenperfumes.bergen_backend.exception.ServicioImagenException;
import com.bergenperfumes.bergen_backend.service.ImagenProductoService;
import com.bergenperfumes.bergen_backend.service.ImgBBService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// Endpoints de imágenes de productos.
// Se ubican bajo /api/v2/productos para quedar cubiertos por la regla
// existente de SecurityConfig: POST /api/v2/productos/** requiere rol ADMIN.
@Slf4j
@RestController
@RequestMapping("/api/v2/productos")
@RequiredArgsConstructor
public class ImagenUploadController {

    private final ImgBBService imgBBService;
    private final ImagenProductoService imagenProductoService;

    // POST - Subir imagen a ImgBB y devolver su URL
    @PostMapping(
            path = "/imagenes/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ImagenSubidaDTO> subirImagen(
            @RequestParam("imagen") MultipartFile imagen) {

        log.info("POST /api/v2/productos/imagenes/upload");

        return ResponseEntity.ok(
                imgBBService.subirImagen(imagen)
        );
    }

    // POST - Asociar una URL de ImgBB como imagen principal del producto
    @PostMapping("/{id}/imagen-principal")
    public ResponseEntity<ProductoDTO> asignarImagenPrincipal(
            @PathVariable Long id,
            @Valid @RequestBody ImagenProductoDTO dto) {

        log.info("POST /api/v2/productos/{}/imagen-principal", id);

        return ResponseEntity.ok(
                imagenProductoService.asignarImagenPrincipal(id, dto)
        );
    }

    // Error 502: ImgBB no respondió correctamente o no está configurado
    @ExceptionHandler(ServicioImagenException.class)
    public ResponseEntity<ErrorResponse> manejarErrorImgBB(
            ServicioImagenException ex,
            HttpServletRequest request) {

        return construirRespuesta(
                HttpStatus.BAD_GATEWAY,
                ex.getMessage(),
                request.getRequestURI()
        );
    }

    // Error 400: la solicitud no incluye el archivo "imagen"
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorResponse> manejarArchivoFaltante(
            MissingServletRequestPartException ex,
            HttpServletRequest request) {

        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Debes seleccionar una imagen",
                request.getRequestURI()
        );
    }

    private ResponseEntity<ErrorResponse> construirRespuesta(
            HttpStatus status,
            String mensaje,
            String ruta) {

        return ResponseEntity
                .status(status)
                .body(new ErrorResponse(
                        LocalDateTime.now(),
                        status.value(),
                        status.getReasonPhrase(),
                        mensaje,
                        ruta
                ));
    }
}
