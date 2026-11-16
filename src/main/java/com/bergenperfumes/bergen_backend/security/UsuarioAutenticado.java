
package com.bergenperfumes.bergen_backend.security;

import java.io.Serializable;

public record UsuarioAutenticado(
    Long idUsuario,
    String correo,
    String rol
) implements Serializable {
}
