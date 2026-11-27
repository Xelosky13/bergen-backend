package com.bergenperfumes.bergen_backend.controller;

import com.bergenperfumes.bergen_backend.service.PedidoService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v2/vendedor/pedidos")
@RequiredArgsConstructor
public class OrdenVendedorController {

    private final PedidoService pedidoService;

}