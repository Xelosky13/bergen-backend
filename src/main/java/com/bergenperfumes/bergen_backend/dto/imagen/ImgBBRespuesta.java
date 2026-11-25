
package com.bergenperfumes.bergen_backend.dto.imagen;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// Respuesta de la API de ImgBB (solo los campos utilizados)
@JsonIgnoreProperties(ignoreUnknown = true)
public record ImgBBRespuesta(
        Datos data,
        Boolean success,
        Integer status
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Datos(
            String url
    ) {
    }
}
