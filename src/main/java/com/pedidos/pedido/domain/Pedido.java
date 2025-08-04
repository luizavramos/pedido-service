package com.pedidos.pedido.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Pedido {

    @EqualsAndHashCode.Include
    private Long id;

    private String pedidoReceiverId;
    private Long clienteId;
    private List<ItemPedido> itens;
    private StatusPedido status;
    private BigDecimal valorTotal;
    private String observacoes;
    private String motivoCancelamento;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Pedido(String pedidoReceiverId, Long clienteId, List<ItemPedido> itens, BigDecimal valorTotal) {
        this();
        validarDados(pedidoReceiverId, clienteId, itens, valorTotal);

        this.pedidoReceiverId = pedidoReceiverId;
        this.clienteId = clienteId;
        this.itens = itens;
        this.valorTotal = valorTotal;
        this.status = StatusPedido.ABERTO;
    }

    private void validarDados(String pedidoReceiverId, Long clienteId, List<ItemPedido> itens, BigDecimal valorTotal) {
        if (pedidoReceiverId == null || pedidoReceiverId.trim().isEmpty()) {
            throw new IllegalArgumentException("ID do pedido receiver é obrigatório");
        }
        if (clienteId == null) {
            throw new IllegalArgumentException("ID do cliente é obrigatório");
        }
        if (itens == null || itens.isEmpty()) {
            throw new IllegalArgumentException("Pedido deve ter pelo menos um item");
        }
        if (valorTotal == null || valorTotal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Valor total deve ser maior que zero");
        }
    }

    public void atualizarStatus(StatusPedido novoStatus) {
        this.status = novoStatus;
        this.updatedAt = LocalDateTime.now();
    }

    public void atualizarStatusComMotivo(StatusPedido novoStatus, String motivo) {
        this.status = novoStatus;
        this.motivoCancelamento = motivo;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isPedidoFechado() {
        return StatusPedido.FECHADO_COM_SUCESSO.equals(this.status) ||
                StatusPedido.FECHADO_SEM_ESTOQUE.equals(this.status) ||
                StatusPedido.FECHADO_SEM_CREDITO.equals(this.status);
    }

    public boolean isPedidoSucesso() {
        return StatusPedido.FECHADO_COM_SUCESSO.equals(this.status);
    }

    public int getQuantidadeTotalItens() {
        return itens.stream().mapToInt(ItemPedido::getQuantidade).sum();
    }

    public BigDecimal recalcularValorTotal() {
        BigDecimal total = itens.stream()
                .map(item -> item.getPrecoUnitario().multiply(BigDecimal.valueOf(item.getQuantidade())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        this.valorTotal = total;
        return total;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @ToString
    @EqualsAndHashCode(onlyExplicitlyIncluded = true)
    public static class ItemPedido {

        @EqualsAndHashCode.Include
        private Long id;

        private String produtoSku;
        private Integer quantidade;
        private BigDecimal precoUnitario;
        private StatusItemPedido status;

        @Builder.Default
        private LocalDateTime createdAt = LocalDateTime.now();

        public ItemPedido(String produtoSku, Integer quantidade, BigDecimal precoUnitario) {
            this();
            validarItem(produtoSku, quantidade, precoUnitario);

            this.produtoSku = produtoSku.trim().toUpperCase();
            this.quantidade = quantidade;
            this.precoUnitario = precoUnitario;
            this.status = StatusItemPedido.PENDENTE;
        }

        private void validarItem(String produtoSku, Integer quantidade, BigDecimal precoUnitario) {
            if (produtoSku == null || produtoSku.trim().isEmpty()) {
                throw new IllegalArgumentException("SKU do produto é obrigatório");
            }
            if (quantidade == null || quantidade <= 0) {
                throw new IllegalArgumentException("Quantidade deve ser maior que zero");
            }
            if (precoUnitario == null || precoUnitario.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Preço unitário deve ser maior que zero");
            }
        }

        public BigDecimal getValorTotal() {
            return precoUnitario.multiply(BigDecimal.valueOf(quantidade));
        }

        public void atualizarStatus(StatusItemPedido novoStatus) {
            this.status = novoStatus;
        }

        public enum StatusItemPedido {
            PENDENTE("Pendente"),
            ESTOQUE_RESERVADO("Estoque Reservado"),
            SEM_ESTOQUE("Sem Estoque"),
            PROCESSADO("Processado"),
            CANCELADO("Cancelado");

            private final String descricao;

            StatusItemPedido(String descricao) {
                this.descricao = descricao;
            }

            public String getDescricao() {
                return descricao;
            }
        }
    }

    public enum StatusPedido {
        ABERTO("Aberto - Aguardando processamento"),
        PROCESSANDO("Em processamento"),
        AGUARDANDO_PAGAMENTO("Aguardando confirmação de pagamento"),
        FECHADO_COM_SUCESSO("Fechado com sucesso"),
        FECHADO_SEM_ESTOQUE("Fechado - Sem estoque"),
        FECHADO_SEM_CREDITO("Fechado - Sem crédito"),
        CANCELADO("Cancelado"),
        ERRO_PROCESSAMENTO("Erro no processamento");

        private final String descricao;

        StatusPedido(String descricao) {
            this.descricao = descricao;
        }

        public String getDescricao() {
            return descricao;
        }
    }
}

