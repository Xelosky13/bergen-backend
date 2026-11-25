
package com.bergenperfumes.bergen_backend.dto.imagen;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Datos para asociar una imagen alojada en ImgBB a un producto
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImagenProductoDTO {

    @NotBlank(message = "La URL de la imagen es obligatoria")
    @Size(max = 2048, message = "La URL de la imagen es demasiado larga")
    private String url;

    @Size(max = 255, message = "El texto alternativo no puede superar 255 caracteres")
    private String textoAlternativo;
}
