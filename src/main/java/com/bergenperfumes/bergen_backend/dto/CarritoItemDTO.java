
package com.bergenperfumes.bergen_backend.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CarritoItemDTO {

    private Long idProducto;

    private String nombre;

    private String marca;

    private String imagen;

    private BigDecimal precio;

    private BigDecimal precioAnterior;

    private Integer stock;

    private Integer cantidad;

    private BigDecimal subtotal;
}
