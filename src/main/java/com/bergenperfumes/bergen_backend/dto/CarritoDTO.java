
package com.bergenperfumes.bergen_backend.dto;

import java.math.BigDecimal;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CarritoDTO {

    private Long idCarrito;

    private List<CarritoItemDTO> items;

    private Integer cantidadTotal;

    private BigDecimal subtotal;

    private BigDecimal total;
}
