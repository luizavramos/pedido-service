package com.pedidos.pedido.gateway.client.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ReservaEstoqueDto {
    private String produtoSku;
    private Integer quantidade;
    private String pedidoId;
}
