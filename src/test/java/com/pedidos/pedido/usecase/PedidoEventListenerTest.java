package com.pedidos.pedido.usecase;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.Acknowledgment;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PedidoEventListenerTest {

    @Mock
    private ProcessarPedidoUsecase processarPedidoUsecase;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private Acknowledgment acknowledgment;

    @InjectMocks
    private PedidoEventListener listener;

    private Map<String, Object> eventoMock;

    @BeforeEach
    void setUp() {
        eventoMock = new HashMap<>();
        eventoMock.put("pedidoId", "receiver123");
        eventoMock.put("clienteId", 1);
        eventoMock.put("valorTotal", "100.00");

        Map<String, Object> item1 = new HashMap<>();
        item1.put("produtoSku", "PROD001");
        item1.put("quantidade", 2);
        item1.put("precoUnitario", "25.00");

        eventoMock.put("itens", Arrays.asList(item1));
    }

    @Test
    @DisplayName("Deve processar evento de pedido recebido")
    void deveProcessarEventoPedidoRecebido() {
        // Arrange
        when(processarPedidoUsecase.criarPedido(any(), any(), any(), any()))
                .thenReturn(new com.pedidos.pedido.domain.Pedido());

        // Act
        listener.processarEventoPedido(eventoMock, "PEDIDO_RECEBIDO", "pedido-events", acknowledgment);

        // Assert
        verify(processarPedidoUsecase).criarPedido(
                eq("receiver123"),
                eq(1L),
                any(),
                eq(new BigDecimal("100.00"))
        );
        verify(processarPedidoUsecase).processarPedido(any());
        verify(acknowledgment).acknowledge();
    }

    @Test
    @DisplayName("Deve ignorar evento não reconhecido")
    void deveIgnorarEventoNaoReconhecido() {
        // Act
        listener.processarEventoPedido(eventoMock, "EVENTO_DESCONHECIDO", "pedido-events", acknowledgment);

        // Assert
        verify(processarPedidoUsecase, never()).criarPedido(any(), any(), any(), any());
        verify(acknowledgment).acknowledge();
    }
}

