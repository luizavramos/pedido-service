package com.pedidos.pedido.gateway;

import com.pedidos.pedido.domain.Pedido;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PedidoGateway {
    Pedido salvar(Pedido pedido);
    Optional<Pedido> buscarPorId(Long id);
    Optional<Pedido> buscarPorPedidoReceiverId(String pedidoReceiverId);
    List<Pedido> buscarPorClienteId(Long clienteId);
    List<Pedido> buscarPorStatus(Pedido.StatusPedido status);
    List<Pedido> buscarPorPeriodo(LocalDateTime inicio, LocalDateTime fim);
    List<Pedido> buscarTodos();
    void deletar(Long id);
    long contarPorStatus(Pedido.StatusPedido status);
}
