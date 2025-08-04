package com.pedidos.pedido.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ItemPedidoTest {

    @Test
    @DisplayName("Deve criar item pedido com dados válidos")
    void deveCriarItemPedidoComDadosValidos() {
        // Arrange
        String produtoSku = "PROD001";
        Integer quantidade = 3;
        BigDecimal precoUnitario = new BigDecimal("15.50");

        // Act
        Pedido.ItemPedido item = new Pedido.ItemPedido(produtoSku, quantidade, precoUnitario);

        // Assert
        assertNotNull(item);
        assertEquals("PROD001", item.getProdutoSku());
        assertEquals(quantidade, item.getQuantidade());
        assertEquals(precoUnitario, item.getPrecoUnitario());
        assertEquals(Pedido.ItemPedido.StatusItemPedido.PENDENTE, item.getStatus());
        assertNotNull(item.getCreatedAt());
    }

    @Test
    @DisplayName("Deve converter SKU para maiúsculo")
    void deveConverterSkuParaMaiusculo() {
        // Arrange & Act
        Pedido.ItemPedido item = new Pedido.ItemPedido("prod001", 1, BigDecimal.TEN);

        // Assert
        assertEquals("PROD001", item.getProdutoSku());
    }

    @Test
    @DisplayName("Deve calcular valor total do item")
    void deveCalcularValorTotalDoItem() {
        // Arrange
        Pedido.ItemPedido item = new Pedido.ItemPedido("PROD001", 4, new BigDecimal("12.50"));

        // Act
        BigDecimal valorTotal = item.getValorTotal();

        // Assert
        assertEquals(new BigDecimal("50.00"), valorTotal);
    }

    @Test
    @DisplayName("Deve lançar exceção para SKU nulo")
    void deveLancarExcecaoParaSkuNulo() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new Pedido.ItemPedido(null, 1, BigDecimal.TEN)
        );
        assertEquals("SKU do produto é obrigatório", exception.getMessage());
    }

    @Test
    @DisplayName("Deve lançar exceção para quantidade zero")
    void deveLancarExcecaoParaQuantidadeZero() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new Pedido.ItemPedido("PROD001", 0, BigDecimal.TEN)
        );
        assertEquals("Quantidade deve ser maior que zero", exception.getMessage());
    }

    @Test
    @DisplayName("Deve lançar exceção para preço zero")
    void deveLancarExcecaoParaPrecoZero() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new Pedido.ItemPedido("PROD001", 1, BigDecimal.ZERO)
        );
        assertEquals("Preço unitário deve ser maior que zero", exception.getMessage());
    }

    @Test
    @DisplayName("Deve atualizar status do item")
    void deveAtualizarStatusDoItem() {
        // Arrange
        Pedido.ItemPedido item = new Pedido.ItemPedido("PROD001", 1, BigDecimal.TEN);

        // Act
        item.atualizarStatus(Pedido.ItemPedido.StatusItemPedido.ESTOQUE_RESERVADO);

        // Assert
        assertEquals(Pedido.ItemPedido.StatusItemPedido.ESTOQUE_RESERVADO, item.getStatus());
    }
}
