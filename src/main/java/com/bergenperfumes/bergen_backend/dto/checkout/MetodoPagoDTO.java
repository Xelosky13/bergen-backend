package com.bergenperfumes.bergen_backend.dto.checkout;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MetodoPagoDTO {

    private Long idMetodoPago;
    private String nombre;
    private String descripcion;

}