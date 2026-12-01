package com.bergenperfumes.bergen_backend.dto.checkout;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DireccionDTO {

    private Long idDireccion;
    private Long idRegion;
    private String nombreRegion;
    private Long idComuna;
    private String nombreComuna;
    private String alias;
    private String calle;
    private String numero;
    private String departamento;
    private String referencia;
    private String codigoPostal;

}