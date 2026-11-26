package com.bergenperfumes.bergen_backend.dto.pedido;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CrearPedidoDTO {

    @NotNull(message = "La dirección es obligatoria")
    @Min(value = 1, message = "La dirección no es válida")
    private Long idDireccion;

    @NotNull(message = "El método de pago es obligatorio")
    @Min(value = 1, message = "El método de pago no es válido")
    private Long idMetodoPago;

    @NotNull(message = "El método de envío es obligatorio")
    @Min(value = 1, message = "El método de envío no es válido")
    private Long idMetodoEnvio;
}