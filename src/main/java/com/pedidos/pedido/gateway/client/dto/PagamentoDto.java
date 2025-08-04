package com.pedidos.pedido.gateway.client.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PagamentoDto {
    private Long pedidoId;
    private BigDecimal valor;
    private String numeroCartao;
}
