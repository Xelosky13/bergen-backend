package com.bergenperfumes.bergen_backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bergenperfumes.bergen_backend.model.Pedido;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    List<Pedido> findByUsuario_IdUsuarioOrderByFechaCreacionDesc(Long idUsuario);

    Optional<Pedido> findByIdPedidoAndUsuario_IdUsuario(Long idPedido, Long idUsuario);

    List<Pedido> findAllByOrderByFechaCreacionDesc();

}