package com.pedidos.pedido.usecase;

import com.pedidos.pedido.domain.Pedido;
import com.pedidos.pedido.exception.PedidoNaoEncontradoException;
import com.pedidos.pedido.gateway.PedidoGateway;
import com.pedidos.pedido.gateway.client.EstoqueServiceClient;
import com.pedidos.pedido.gateway.client.PagamentoServiceClient;
import com.pedidos.pedido.gateway.client.dto.PagamentoDto;
import com.pedidos.pedido.gateway.client.dto.ReservaEstoqueDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProcessarPedidoUsecaseTest {

    @Mock
    private PedidoGateway pedidoGateway;

    @Mock
    private EstoqueServiceClient estoqueServiceClient;

    @Mock
    private PagamentoServiceClient pagamentoServiceClient;

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @InjectMocks
    private ProcessarPedidoUsecase usecase;

    private Pedido pedidoMock;
    private List<Pedido.ItemPedido> itensMock;

    @BeforeEach
    void setUp() {
        itensMock = Arrays.asList(
                new Pedido.ItemPedido("PROD001", 2, new BigDecimal("25.00")),
                new Pedido.ItemPedido("PROD002", 1, new BigDecimal("50.00"))
        );

        pedidoMock = new Pedido("receiver123", 1L, itensMock, new BigDecimal("100.00"));
        pedidoMock.setId(1L);
    }

    @Test
    @DisplayName("Deve criar pedido com sucesso")
    void deveCriarPedidoComSucesso() {
        // Arrange
        when(pedidoGateway.salvar(any(Pedido.class))).thenReturn(pedidoMock);

        // Act
        Pedido resultado = usecase.criarPedido("receiver123", 1L, itensMock, new BigDecimal("100.00"));

        // Assert
        assertThat(resultado).isNotNull();
        assertThat(resultado.getPedidoReceiverId()).isEqualTo("receiver123");
        assertThat(resultado.getClienteId()).isEqualTo(1L);
        assertThat(resultado.getValorTotal()).isEqualTo(new BigDecimal("100.00"));

        verify(pedidoGateway).salvar(any(Pedido.class));
        verify(kafkaTemplate).send(eq("pedido-status-events"), any());
    }

    @Test
    @DisplayName("Deve processar pedido com sucesso completo")
    void deveProcessarPedidoComSucessoCompleto() {
        // Arrange
        when(pedidoGateway.buscarPorId(1L)).thenReturn(Optional.of(pedidoMock));
        when(pedidoGateway.salvar(any(Pedido.class))).thenReturn(pedidoMock);
        when(pagamentoServiceClient.processarPagamento(any(PagamentoDto.class))).thenReturn(true);

        // Act
        usecase.processarPedido(1L);

        // Assert
        verify(pedidoGateway).buscarPorId(1L);
        verify(estoqueServiceClient, times(2)).reservarEstoque(any(ReservaEstoqueDto.class));
        verify(pagamentoServiceClient).processarPagamento(any(PagamentoDto.class));
        verify(estoqueServiceClient, times(2)).confirmarReserva(any(ReservaEstoqueDto.class));
        verify(pedidoGateway, atLeast(4)).salvar(any(Pedido.class)); // Várias atualizações de status


    }

    @Test
    @DisplayName("Deve processar pedido com falha no estoque")
    void deveProcessarPedidoComFalhaNoEstoque() {
        // Arrange
        when(pedidoGateway.buscarPorId(1L)).thenReturn(Optional.of(pedidoMock));
        when(pedidoGateway.salvar(any(Pedido.class))).thenReturn(pedidoMock);
        doThrow(new RuntimeException("Estoque insuficiente"))
                .when(estoqueServiceClient).reservarEstoque(any(ReservaEstoqueDto.class));

        // Act
        usecase.processarPedido(1L);

        // Assert
        verify(pedidoGateway).buscarPorId(1L);
        verify(estoqueServiceClient).reservarEstoque(any(ReservaEstoqueDto.class));
        verify(pagamentoServiceClient, never()).processarPagamento(any());
        verify(pedidoGateway, atLeast(2)).salvar(any(Pedido.class));
        verify(kafkaTemplate, atLeast(2)).send(eq("pedido-status-events"), any());
    }

    @Test
    @DisplayName("Deve processar pedido com falha no pagamento")
    void deveProcessarPedidoComFalhaNoPagamento() {
        // Arrange
        when(pedidoGateway.buscarPorId(1L)).thenReturn(Optional.of(pedidoMock));
        when(pedidoGateway.salvar(any(Pedido.class))).thenReturn(pedidoMock);
        when(pagamentoServiceClient.processarPagamento(any(PagamentoDto.class))).thenReturn(false);

        // Act
        usecase.processarPedido(1L);

        // Assert
        verify(pedidoGateway).buscarPorId(1L);
        verify(estoqueServiceClient, times(2)).reservarEstoque(any(ReservaEstoqueDto.class));
        verify(pagamentoServiceClient).processarPagamento(any(PagamentoDto.class));
        verify(estoqueServiceClient, times(2)).liberarReserva(any(ReservaEstoqueDto.class));
        verify(pedidoGateway, atLeast(3)).salvar(any(Pedido.class));
    }

    @Test
    @DisplayName("Deve lançar exceção quando pedido não for encontrado")
    void deveLancarExcecaoQuandoPedidoNaoForEncontrado() {
        // Arrange
        when(pedidoGateway.buscarPorId(999L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> usecase.processarPedido(999L))
                .isInstanceOf(PedidoNaoEncontradoException.class)
                .hasMessage("Pedido não encontrado: 999");

        verify(pedidoGateway).buscarPorId(999L);
        verify(estoqueServiceClient, never()).reservarEstoque(any());
        verify(pagamentoServiceClient, never()).processarPagamento(any());
    }

    @Test
    @DisplayName("Deve buscar pedido por ID")
    void deveBuscarPedidoPorId() {
        // Arrange
        when(pedidoGateway.buscarPorId(1L)).thenReturn(Optional.of(pedidoMock));

        // Act
        Pedido resultado = usecase.buscarPedidoPorId(1L);

        // Assert
        assertThat(resultado).isNotNull();
        assertThat(resultado.getId()).isEqualTo(1L);
        verify(pedidoGateway).buscarPorId(1L);
    }

    @Test
    @DisplayName("Deve buscar pedidos por cliente")
    void deveBuscarPedidosPorCliente() {
        // Arrange
        List<Pedido> pedidos = Arrays.asList(pedidoMock);
        when(pedidoGateway.buscarPorClienteId(1L)).thenReturn(pedidos);

        // Act
        List<Pedido> resultado = usecase.buscarPedidosPorCliente(1L);

        // Assert
        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getClienteId()).isEqualTo(1L);
        verify(pedidoGateway).buscarPorClienteId(1L);
    }
}
