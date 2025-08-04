package com.pedidos.pedido.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PedidoTest {

    @Test
    @DisplayName("Deve criar pedido com dados válidos")
    void deveCriarPedidoComDadosValidos() {
        // Arrange
        String pedidoReceiverId = "507f1f77bcf86cd799439011";
        Long clienteId = 1L;
        List<Pedido.ItemPedido> itens = Arrays.asList(
                new Pedido.ItemPedido("PROD001", 2, new BigDecimal("25.00"))
        );
        BigDecimal valorTotal = new BigDecimal("50.00");

        // Act
        Pedido pedido = new Pedido(pedidoReceiverId, clienteId, itens, valorTotal);

        // Assert
        assertNotNull(pedido);
        assertEquals(pedidoReceiverId, pedido.getPedidoReceiverId());
        assertEquals(clienteId, pedido.getClienteId());
        assertEquals(1, pedido.getItens().size());
        assertEquals(valorTotal, pedido.getValorTotal());
        assertEquals(Pedido.StatusPedido.ABERTO, pedido.getStatus());
        assertNotNull(pedido.getCreatedAt());
        assertNotNull(pedido.getUpdatedAt());
    }

    @Test
    @DisplayName("Deve lançar exceção para pedido receiver ID nulo")
    void deveLancarExcecaoParaPedidoReceiverIdNulo() {
        // Arrange
        List<Pedido.ItemPedido> itens = Arrays.asList(
                new Pedido.ItemPedido("PROD001", 1, BigDecimal.TEN)
        );

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new Pedido(null, 1L, itens, new BigDecimal("10.00"))
        );
        assertEquals("ID do pedido receiver é obrigatório", exception.getMessage());
    }

    @Test
    @DisplayName("Deve lançar exceção para cliente ID nulo")
    void deveLancarExcecaoParaClienteIdNulo() {
        // Arrange
        List<Pedido.ItemPedido> itens = Arrays.asList(
                new Pedido.ItemPedido("PROD001", 1, BigDecimal.TEN)
        );

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new Pedido("receiver123", null, itens, new BigDecimal("10.00"))
        );
        assertEquals("ID do cliente é obrigatório", exception.getMessage());
    }

    @Test
    @DisplayName("Deve lançar exceção para lista de itens vazia")
    void deveLancarExcecaoParaListaItensVazia() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new Pedido("receiver123", 1L, Arrays.asList(), new BigDecimal("10.00"))
        );
        assertEquals("Pedido deve ter pelo menos um item", exception.getMessage());
    }

    @Test
    @DisplayName("Deve lançar exceção para valor total inválido")
    void deveLancarExcecaoParaValorTotalInvalido() {
        // Arrange
        List<Pedido.ItemPedido> itens = Arrays.asList(
                new Pedido.ItemPedido("PROD001", 1, BigDecimal.TEN)
        );

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new Pedido("receiver123", 1L, itens, BigDecimal.ZERO)
        );
        assertEquals("Valor total deve ser maior que zero", exception.getMessage());
    }

    @Test
    @DisplayName("Deve atualizar status do pedido")
    void deveAtualizarStatusPedido() {
        // Arrange
        Pedido pedido = criarPedidoTeste();
        LocalDateTime updatedAtAntes = pedido.getUpdatedAt();

        // Act
        pedido.atualizarStatus(Pedido.StatusPedido.PROCESSANDO);

        // Assert
        assertEquals(Pedido.StatusPedido.PROCESSANDO, pedido.getStatus());
    }

    @Test
    @DisplayName("Deve atualizar status do pedido com motivo")
    void deveAtualizarStatusPedidoComMotivo() {
        // Arrange
        Pedido pedido = criarPedidoTeste();
        String motivo = "Estoque insuficiente";

        // Act
        pedido.atualizarStatusComMotivo(Pedido.StatusPedido.FECHADO_SEM_ESTOQUE, motivo);

        // Assert
        assertEquals(Pedido.StatusPedido.FECHADO_SEM_ESTOQUE, pedido.getStatus());
        assertEquals(motivo, pedido.getMotivoCancelamento());
        assertNotNull(pedido.getUpdatedAt());
    }

    @Test
    @DisplayName("Deve calcular quantidade total de itens")
    void deveCalcularQuantidadeTotalItens() {
        // Arrange
        List<Pedido.ItemPedido> itens = Arrays.asList(
                new Pedido.ItemPedido("PROD001", 2, new BigDecimal("10.00")),
                new Pedido.ItemPedido("PROD002", 3, new BigDecimal("15.00"))
        );
        Pedido pedido = new Pedido("receiver123", 1L, itens, new BigDecimal("75.00"));

        // Act
        int quantidadeTotal = pedido.getQuantidadeTotalItens();

        // Assert
        assertEquals(5, quantidadeTotal);
    }

    @Test
    @DisplayName("Deve recalcular valor total")
    void deveRecalcularValorTotal() {
        // Arrange
        List<Pedido.ItemPedido> itens = Arrays.asList(
                new Pedido.ItemPedido("PROD001", 2, new BigDecimal("10.00")),
                new Pedido.ItemPedido("PROD002", 3, new BigDecimal("15.00"))
        );
        Pedido pedido = new Pedido("receiver123", 1L, itens, new BigDecimal("65.00"));

        // Act
        BigDecimal valorRecalculado = pedido.recalcularValorTotal();

        // Assert
        assertEquals(new BigDecimal("65.00"), valorRecalculado);
        assertEquals(new BigDecimal("65.00"), pedido.getValorTotal());
    }

    @Test
    @DisplayName("Deve verificar se pedido está fechado")
    void deveVerificarSePedidoEstaFechado() {
        // Arrange
        Pedido pedido = criarPedidoTeste();

        // Act & Assert
        assertFalse(pedido.isPedidoFechado());
        assertFalse(pedido.isPedidoSucesso());

        pedido.atualizarStatus(Pedido.StatusPedido.FECHADO_COM_SUCESSO);
        assertTrue(pedido.isPedidoFechado());
        assertTrue(pedido.isPedidoSucesso());

        pedido.atualizarStatus(Pedido.StatusPedido.FECHADO_SEM_ESTOQUE);
        assertTrue(pedido.isPedidoFechado());
        assertFalse(pedido.isPedidoSucesso());
    }

    private Pedido criarPedidoTeste() {
        List<Pedido.ItemPedido> itens = Arrays.asList(
                new Pedido.ItemPedido("TESTE001", 2, new BigDecimal("25.00"))
        );
        return new Pedido("receiver123", 1L, itens, new BigDecimal("50.00"));
    }
}
