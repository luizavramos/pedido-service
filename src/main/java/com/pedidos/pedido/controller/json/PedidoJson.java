package com.pedidos.pedido.controller.json;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pedidos.pedido.domain.Pedido;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Representação JSON de um pedido")
public class PedidoJson {

    @Schema(description = "ID único do pedido", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(description = "ID do pedido receiver", example = "507f1f77bcf86cd799439011", accessMode = Schema.AccessMode.READ_ONLY)
    private String pedidoReceiverId;

    @Schema(description = "ID do cliente", example = "1")
    private Long clienteId;

    @Schema(description = "Lista de itens do pedido")
    private List<ItemPedidoJson> itens;

    @Schema(description = "Status do pedido", example = "FECHADO_COM_SUCESSO")
    private String status;

    @Schema(description = "Descrição do status", accessMode = Schema.AccessMode.READ_ONLY)
    private String statusDescricao;

    @Schema(description = "Valor total do pedido", example = "150.75")
    private BigDecimal valorTotal;

    @Schema(description = "Observações do pedido")
    private String observacoes;

    @Schema(description = "Motivo do cancelamento")
    private String motivoCancelamento;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @Schema(description = "Data de criação", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @Schema(description = "Data de atualização", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime updatedAt;

    @Schema(description = "Quantidade total de itens", accessMode = Schema.AccessMode.READ_ONLY)
    private Integer quantidadeTotalItens;

    @Schema(description = "Indica se o pedido foi fechado", accessMode = Schema.AccessMode.READ_ONLY)
    private Boolean pedidoFechado;

    @Schema(description = "Indica se o pedido foi bem-sucedido", accessMode = Schema.AccessMode.READ_ONLY)
    private Boolean pedidoSucesso;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Schema(description = "Item do pedido")
    public static class ItemPedidoJson {
        @Schema(description = "ID do item", accessMode = Schema.AccessMode.READ_ONLY)
        private Long id;

        @Schema(description = "SKU do produto", example = "PROD001")
        private String produtoSku;

        @Schema(description = "Quantidade", example = "2")
        private Integer quantidade;

        @Schema(description = "Preço unitário", example = "25.50")
        private BigDecimal precoUnitario;

        @Schema(description = "Valor total do item", accessMode = Schema.AccessMode.READ_ONLY)
        private BigDecimal valorTotal;

        @Schema(description = "Status do item", example = "PROCESSADO")
        private String status;

        @Schema(description = "Descrição do status", accessMode = Schema.AccessMode.READ_ONLY)
        private String statusDescricao;

        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        @Schema(description = "Data de criação", accessMode = Schema.AccessMode.READ_ONLY)
        private LocalDateTime createdAt;
    }

    public static PedidoJson fromDomain(Pedido pedido) {
        return PedidoJson.builder()
                .id(pedido.getId())
                .pedidoReceiverId(pedido.getPedidoReceiverId())
                .clienteId(pedido.getClienteId())
                .itens(pedido.getItens() != null ? pedido.getItens().stream()
                        .map(item -> ItemPedidoJson.builder()
                                .id(item.getId())
                                .produtoSku(item.getProdutoSku())
                                .quantidade(item.getQuantidade())
                                .precoUnitario(item.getPrecoUnitario())
                                .valorTotal(item.getValorTotal())
                                .status(item.getStatus() != null ? item.getStatus().name() : null)
                                .statusDescricao(item.getStatus() != null ? item.getStatus().getDescricao() : null)
                                .createdAt(item.getCreatedAt())
                                .build())
                        .toList() : null)
                .status(pedido.getStatus().name())
                .statusDescricao(pedido.getStatus().getDescricao())
                .valorTotal(pedido.getValorTotal())
                .observacoes(pedido.getObservacoes())
                .motivoCancelamento(pedido.getMotivoCancelamento())
                .createdAt(pedido.getCreatedAt())
                .updatedAt(pedido.getUpdatedAt())
                .quantidadeTotalItens(pedido.getQuantidadeTotalItens())
                .pedidoFechado(pedido.isPedidoFechado())
                .pedidoSucesso(pedido.isPedidoSucesso())
                .build();
    }
}

