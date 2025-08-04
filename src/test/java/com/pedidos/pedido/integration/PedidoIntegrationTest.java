package com.pedidos.pedido.integration;

import com.pedidos.pedido.domain.Pedido;
import com.pedidos.pedido.gateway.database.jpa.entity.PedidoEntity;
import com.pedidos.pedido.gateway.database.jpa.repository.PedidoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PedidoIntegrationTest {

    @Autowired
    private PedidoRepository pedidoRepository;

    @BeforeEach
    void setUp() {
        pedidoRepository.deleteAll();
    }

    @Test
    @DisplayName("Deve salvar e buscar pedido no banco H2")
    void deveSalvarEBuscarPedidoNoBancoH2() {
        // Arrange
        PedidoEntity entity = PedidoEntity.builder()
                .pedidoReceiverId("receiver123")
                .clienteId(1L)
                .status(Pedido.StatusPedido.ABERTO)
                .valorTotal(new BigDecimal("150.00"))
                .build();

        // Act
        PedidoEntity entitySalva = pedidoRepository.save(entity);

        // Assert
        assertThat(entitySalva.getId()).isNotNull();
        assertThat(entitySalva.getPedidoReceiverId()).isEqualTo("receiver123");
        assertThat(entitySalva.getClienteId()).isEqualTo(1L);
        assertThat(entitySalva.getStatus()).isEqualTo(Pedido.StatusPedido.ABERTO);
        assertThat(entitySalva.getValorTotal()).isEqualTo(new BigDecimal("150.00"));
        assertThat(entitySalva.getCreatedAt()).isNotNull();
        assertThat(entitySalva.getUpdatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Deve buscar pedido por ID")
    void deveBuscarPedidoPorId() {
        // Arrange
        PedidoEntity entity = criarPedidoParaTeste(Pedido.StatusPedido.PROCESSANDO);
        PedidoEntity entitySalva = pedidoRepository.save(entity);

        // Act
        Optional<PedidoEntity> entityEncontrada = pedidoRepository.findById(entitySalva.getId());

        // Assert
        assertThat(entityEncontrada).isPresent();
        assertThat(entityEncontrada.get().getId()).isEqualTo(entitySalva.getId());
        assertThat(entityEncontrada.get().getStatus()).isEqualTo(Pedido.StatusPedido.PROCESSANDO);
    }

    @Test
    @DisplayName("Deve buscar pedidos por cliente ID")
    void deveBuscarPedidosPorClienteId() {
        // Arrange
        Long clienteId = 1L;
        criarESalvarPedidoParaTeste("receiver1", clienteId, Pedido.StatusPedido.ABERTO);
        criarESalvarPedidoParaTeste("receiver2", clienteId, Pedido.StatusPedido.PROCESSANDO);
        criarESalvarPedidoParaTeste("receiver3", 2L, Pedido.StatusPedido.ABERTO); // Cliente diferente

        // Act
        List<PedidoEntity> pedidosDoCliente = pedidoRepository.findByClienteIdOrderByCreatedAtDesc(clienteId);

        // Assert
        assertThat(pedidosDoCliente).hasSize(2);
        assertThat(pedidosDoCliente).allMatch(p -> p.getClienteId().equals(clienteId));
    }

    @Test
    @DisplayName("Deve contar pedidos por status")
    void deveContarPedidosPorStatus() {
        // Arrange
        criarESalvarPedidoParaTeste("receiver1", 1L, Pedido.StatusPedido.ABERTO);
        criarESalvarPedidoParaTeste("receiver2", 1L, Pedido.StatusPedido.FECHADO_COM_SUCESSO);
        criarESalvarPedidoParaTeste("receiver3", 1L, Pedido.StatusPedido.FECHADO_COM_SUCESSO);

        // Act
        long countAbertos = pedidoRepository.countByStatus(Pedido.StatusPedido.ABERTO);
        long countSucesso = pedidoRepository.countByStatus(Pedido.StatusPedido.FECHADO_COM_SUCESSO);

        // Assert
        assertThat(countAbertos).isEqualTo(1);
        assertThat(countSucesso).isEqualTo(2);
    }

    @Test
    @DisplayName("Deve buscar pedidos por status")
    void deveBuscarPedidosPorStatus() {
        // Arrange
        criarESalvarPedidoParaTeste("receiver1", 1L, Pedido.StatusPedido.PROCESSANDO);
        criarESalvarPedidoParaTeste("receiver2", 2L, Pedido.StatusPedido.PROCESSANDO);
        criarESalvarPedidoParaTeste("receiver3", 3L, Pedido.StatusPedido.FECHADO_COM_SUCESSO);

        // Act
        List<PedidoEntity> pedidosProcessando = pedidoRepository.findByStatusOrderByCreatedAtDesc(Pedido.StatusPedido.PROCESSANDO);

        // Assert
        assertThat(pedidosProcessando).hasSize(2);
        assertThat(pedidosProcessando).allMatch(p -> p.getStatus().equals(Pedido.StatusPedido.PROCESSANDO));
    }

    private PedidoEntity criarPedidoParaTeste(Pedido.StatusPedido status) {
        return PedidoEntity.builder()
                .pedidoReceiverId("receiver" + System.currentTimeMillis())
                .clienteId(1L)
                .status(status)
                .valorTotal(new BigDecimal("100.00"))
                .build();
    }

    private void criarESalvarPedidoParaTeste(String receiverId, Long clienteId, Pedido.StatusPedido status) {
        PedidoEntity entity = PedidoEntity.builder()
                .pedidoReceiverId(receiverId)
                .clienteId(clienteId)
                .status(status)
                .valorTotal(new BigDecimal("100.00"))
                .build();
        pedidoRepository.save(entity);
    }
}
