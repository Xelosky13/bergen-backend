package com.bergenperfumes.bergen_backend.controller;

import com.bergenperfumes.bergen_backend.security.ServicioUsuarioAutenticado;
import com.bergenperfumes.bergen_backend.service.PedidoService;
import com.bergenperfumes.bergen_backend.dto.pedido.CrearPedidoDTO;
import com.bergenperfumes.bergen_backend.dto.pedido.PedidoDTO;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@RestController
@RequestMapping("/api/v2/pedidos")
@RequiredArgsConstructor
public class PedidoController {

    private final PedidoService pedidoService;
    private final ServicioUsuarioAutenticado servicioUsuarioAutenticado;

    // Crear un pedido para el usuario autenticado
    @PostMapping
    public ResponseEntity<PedidoDTO> crearPedido(
            @Valid @RequestBody CrearPedidoDTO dto
    ) {

        Long idUsuario =
                servicioUsuarioAutenticado.obtenerIdUsuario();

        PedidoDTO pedido =
                pedidoService.crearPedido(idUsuario, dto);

        return ResponseEntity.status(HttpStatus.CREATED).body(pedido);
    }


    // Consultar el historial de pedidos del usuario autenticado
    @GetMapping
    public ResponseEntity<List<PedidoDTO>> obtenerPedidos() {

        Long idUsuario =
                servicioUsuarioAutenticado.obtenerIdUsuario();

        List<PedidoDTO> pedidos =
                pedidoService.obtenerPedidosUsuario(idUsuario);

        return ResponseEntity.ok(pedidos);
    }

    // Consultar un pedido específico del usuario autenticado
    @GetMapping("/{idPedido}")
    public ResponseEntity<PedidoDTO> obtenerPedido(
            @PathVariable Long idPedido
    ) {

        Long idUsuario =
                servicioUsuarioAutenticado.obtenerIdUsuario();

        PedidoDTO pedido =
                pedidoService.obtenerPedidoUsuario(idPedido, idUsuario);

        return ResponseEntity.ok(pedido);
    }
    
}