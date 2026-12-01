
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

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(
        name = "Imágenes de productos",
        description = "Carga de imágenes a ImgBB a través del servidor (solo ADMIN). "
                + "La clave de ImgBB nunca se expone al cliente."
)
public class ImagenUploadController {

    private final ImgBBService imgBBService;
    private final ImagenProductoService imagenProductoService;

    // POST - Subir imagen a ImgBB y devolver su URL
    @Operation(
            summary = "Subir una imagen a ImgBB",
            description = "Recibe el archivo en el campo multipart `imagen` (JPG, PNG o WEBP, hasta 1 MB), "
                    + "lo sube a ImgBB y devuelve la URL pública. No modifica ningún producto. "
                    + "Requiere sesión con rol ADMIN y token CSRF."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Imagen subida; devuelve su URL"),
            @ApiResponse(responseCode = "400", description = "Falta el archivo, está vacío, supera 1 MB o el formato no está permitido"),
            @ApiResponse(responseCode = "401", description = "Sin sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El usuario no tiene rol ADMIN o falta el token CSRF"),
            @ApiResponse(responseCode = "502", description = "ImgBB no respondió correctamente o el servidor no tiene configurada la clave")
    })
    @PostMapping(
            path = "/imagenes/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ImagenSubidaDTO> subirImagen(
            @Parameter(description = "Archivo de imagen: JPG, PNG o WEBP de hasta 1 MB")
            @RequestParam("imagen") MultipartFile imagen) {

        log.info("POST /api/v2/productos/imagenes/upload");

        return ResponseEntity.ok(
                imgBBService.subirImagen(imagen)
        );
    }

    // POST - Asociar una URL de ImgBB como imagen principal del producto
    @Operation(
            summary = "Asignar la imagen principal de un producto",
            description = "Guarda una URL de ImgBB (https://i.ibb.co/...) como imagen principal del producto. "
                    + "Las imágenes anteriores dejan de ser principales. "
                    + "Requiere sesión con rol ADMIN y token CSRF."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Imagen asignada; devuelve el producto actualizado"),
            @ApiResponse(responseCode = "400", description = "La URL está vacía, no es válida o no pertenece a ImgBB"),
            @ApiResponse(responseCode = "401", description = "Sin sesión iniciada"),
            @ApiResponse(responseCode = "403", description = "El usuario no tiene rol ADMIN o falta el token CSRF"),
            @ApiResponse(responseCode = "404", description = "El producto no existe")
    })
    @PostMapping("/{id}/imagen-principal")
    public ResponseEntity<ProductoDTO> asignarImagenPrincipal(
            @Parameter(description = "ID del producto", example = "1")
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
