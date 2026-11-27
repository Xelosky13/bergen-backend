package com.bergenperfumes.bergen_backend.controller;

import com.bergenperfumes.bergen_backend.service.PedidoService;
import lombok.RequiredArgsConstructor;
import java.util.List;
import com.bergenperfumes.bergen_backend.dto.pedido.PedidoDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;

@RestController
@RequestMapping("/api/v2/vendedor/pedidos")
@RequiredArgsConstructor
public class OrdenVendedorController {

    private final PedidoService pedidoService;


    // Consulta todos los pedidos para el vendedor
    @GetMapping
    public ResponseEntity<List<PedidoDTO>> obtenerPedidos() {

        List<PedidoDTO> pedidos =
                pedidoService.obtenerPedidosVendedor();

        return ResponseEntity.ok(pedidos);
    }

    // Consultar un pedido específico para el vendedor
    @GetMapping("/{idPedido}")
    public ResponseEntity<PedidoDTO> obtenerPedido(
            @PathVariable Long idPedido
    ) {

        PedidoDTO pedido =
                pedidoService.obtenerPedidoVendedor(idPedido);

        return ResponseEntity.ok(pedido);
    }
}