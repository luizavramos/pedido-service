package com.pedidos.pedido.gateway.client;

import com.pedidos.pedido.gateway.client.dto.PagamentoDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "pagamento-service", url = "${services.pagamento.url:http://localhost:8085}")
public interface PagamentoServiceClient {

    @PostMapping("/api/pagamentos")
    boolean processarPagamento(@RequestBody PagamentoDto pagamento);
}
