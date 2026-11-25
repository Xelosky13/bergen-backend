
package com.bergenperfumes.bergen_backend.dto.imagen;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Respuesta enviada a React después de subir una imagen a ImgBB
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImagenSubidaDTO {

    // URL pública de la imagen alojada en ImgBB
    private String url;
}
