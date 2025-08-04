package com.pedidos.pedido.gateway.client;

import com.pedidos.pedido.gateway.client.dto.ReservaEstoqueDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "estoque-service", url = "${services.estoque.url:http://localhost:8082}")
public interface EstoqueServiceClient {

    @PostMapping("/api/estoque/reservar")
    void reservarEstoque(@RequestBody ReservaEstoqueDto reserva);

    @PostMapping("/api/estoque/liberar")
    void liberarReserva(@RequestBody ReservaEstoqueDto reserva);

    @PostMapping("/api/estoque/confirmar")
    void confirmarReserva(@RequestBody ReservaEstoqueDto reserva);
}

