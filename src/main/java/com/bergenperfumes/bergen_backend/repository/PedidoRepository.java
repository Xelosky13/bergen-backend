package com.bergenperfumes.bergen_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bergenperfumes.bergen_backend.model.Pedido;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

}