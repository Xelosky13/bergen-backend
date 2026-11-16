
package com.bergenperfumes.bergen_backend.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class ServicioUsuarioAutenticado {

    public Long obtenerIdUsuario() {

        Authentication autenticacion = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (autenticacion == null
                || !autenticacion.isAuthenticated()
                || !(autenticacion.getPrincipal()
                        instanceof UsuarioAutenticado usuario)) {

            throw new IllegalStateException(
                    "No existe un usuario autenticado"
            );
        }

        return usuario.idUsuario();
    }
}
