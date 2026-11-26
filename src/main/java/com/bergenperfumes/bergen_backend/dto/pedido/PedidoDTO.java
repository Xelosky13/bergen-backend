package com.bergenperfumes.bergen_backend.dto.pedido;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PedidoDTO {

    private Long idPedido;

    private Long idUsuario;

    private String estado;

    private Long idDireccion;

    private String metodoPago;

    private String metodoEnvio;

    private LocalDateTime fechaCreacion;

    private LocalDateTime fechaConfirmacion;

    private BigDecimal subtotal;

    private BigDecimal costoEnvio;

    private BigDecimal total;

    private String observaciones;

    private List<DetallePedidoDTO> detalles;
}