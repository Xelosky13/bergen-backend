package com.bergenperfumes.bergen_backend.dto.checkout;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MetodoEnvioDTO {

    private Long idMetodoEnvio;
    private String nombre;
    private String descripcion;
    private BigDecimal costo;
    private Integer plazoEstimadoDias;

}