
package com.bergenperfumes.bergen_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioDTO {

    private Long idUsuario;

    private String rut;

    private String nombre;

    private String apellidos;

    private String correo;

    private String rol;
}
