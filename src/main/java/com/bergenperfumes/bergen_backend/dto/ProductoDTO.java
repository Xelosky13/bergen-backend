
package com.bergenperfumes.bergen_backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductoDTO {

    private Long idProducto;

    @NotNull(message = "La categoría es obligatoria")
    private Long idCategoria;

    private String nombreCategoria;

    @NotNull(message = "La marca es obligatoria")
    private Long idMarca;

    private String nombreMarca;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 150, message = "El nombre no puede superar 150 caracteres")
    private String nombre;

    private String descripcion;

    @NotNull(message = "El precio es obligatorio")
    @PositiveOrZero(message = "El precio no puede ser negativo")
    private BigDecimal precio;

    @PositiveOrZero(message = "El precio de oferta no puede ser negativo")
    private BigDecimal precioOferta;

    @NotNull(message = "El stock es obligatorio")
    @PositiveOrZero(message = "El stock no puede ser negativo")
    private Integer stock;

    @Positive(message = "El volumen debe ser mayor que cero")
    private Integer volumenMl;

    private Boolean destacado;

    private Boolean activo;

    private LocalDateTime fechaCreacion;

    // URL de la imagen principal del producto
    private String imagenPrincipal;
}
