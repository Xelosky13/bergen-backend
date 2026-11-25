
package com.bergenperfumes.bergen_backend.exception;

// Error al comunicarse con el servicio externo de imágenes (ImgBB).
// El mensaje se muestra al usuario, por lo que nunca debe incluir la clave de la API.
public class ServicioImagenException extends RuntimeException {

    public ServicioImagenException(String mensaje) {
        super(mensaje);
    }
}
