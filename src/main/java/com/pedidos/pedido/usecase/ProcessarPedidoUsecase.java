package com.pedidos.pedido.usecase;

import com.pedidos.pedido.domain.Pedido;
import com.pedidos.pedido.exception.PedidoNaoEncontradoException;
import com.pedidos.pedido.gateway.PedidoGateway;
import com.pedidos.pedido.gateway.client.EstoqueServiceClient;
import com.pedidos.pedido.gateway.client.PagamentoServiceClient;
import com.pedidos.pedido.gateway.client.dto.ReservaEstoqueDto;
import com.pedidos.pedido.gateway.client.dto.PagamentoDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProcessarPedidoUsecase {

    private final PedidoGateway pedidoGateway;
    private final EstoqueServiceClient estoqueServiceClient;
    private final PagamentoServiceClient pagamentoServiceClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private static final String PEDIDO_TOPIC = "pedido-status-events";

    @Transactional
    public Pedido criarPedido(String pedidoReceiverId, Long clienteId,
                              List<Pedido.ItemPedido> itens, BigDecimal valorTotal) {
        log.info("Criando pedido. Receiver ID: {}, Cliente: {}", pedidoReceiverId, clienteId);

        Pedido pedido = new Pedido(pedidoReceiverId, clienteId, itens, valorTotal);
        Pedido pedidoSalvo = pedidoGateway.salvar(pedido);

        publicarEvento("PEDIDO_CRIADO", pedidoSalvo);

        log.info("Pedido criado com sucesso. ID: {}", pedidoSalvo.getId());
        return pedidoSalvo;
    }

    @Transactional
    public void processarPedido(Long pedidoId) {
        log.info("Iniciando processamento do pedido ID: {}", pedidoId);

        Pedido pedido = pedidoGateway.buscarPorId(pedidoId)
                .orElseThrow(() -> new PedidoNaoEncontradoException("Pedido não encontrado: " + pedidoId));

        try {
            // 1. Atualizar status para processando
            pedido.atualizarStatus(Pedido.StatusPedido.PROCESSANDO);
            pedidoGateway.salvar(pedido);
            publicarEvento("PEDIDO_PROCESSANDO", pedido);

            // 2. Processar reserva de estoque
            boolean estoqueReservado = processarEstoque(pedido);

            if (!estoqueReservado) {
                finalizarPedidoSemEstoque(pedido);
                return;
            }

            // 3. Processar pagamento
            boolean pagamentoAprovado = processarPagamento(pedido);

            if (!pagamentoAprovado) {
                liberarEstoqueEFinalizarSemCredito(pedido);
                return;
            }

            // 4. Confirmar reserva de estoque
            confirmarEstoque(pedido);

            // 5. Finalizar pedido com sucesso
            finalizarPedidoComSucesso(pedido);

        } catch (Exception e) {
            log.error("Erro ao processar pedido {}: {}", pedidoId, e.getMessage(), e);
            finalizarPedidoComErro(pedido, e.getMessage());
        }
    }

    private boolean processarEstoque(Pedido pedido) {
        log.info("Processando estoque para pedido ID: {}", pedido.getId());

        try {
            for (Pedido.ItemPedido item : pedido.getItens()) {
                ReservaEstoqueDto reserva = ReservaEstoqueDto.builder()
                        .produtoSku(item.getProdutoSku())
                        .quantidade(item.getQuantidade())
                        .pedidoId(pedido.getId().toString())
                        .build();

                estoqueServiceClient.reservarEstoque(reserva);
                item.atualizarStatus(Pedido.ItemPedido.StatusItemPedido.ESTOQUE_RESERVADO);

                log.debug("Estoque reservado para item: {} - Quantidade: {}",
                        item.getProdutoSku(), item.getQuantidade());
            }

            pedidoGateway.salvar(pedido);
            return true;

        } catch (Exception e) {
            log.error("Erro ao reservar estoque para pedido {}: {}", pedido.getId(), e.getMessage());

            // Marcar itens sem estoque
            pedido.getItens().forEach(item ->
                    item.atualizarStatus(Pedido.ItemPedido.StatusItemPedido.SEM_ESTOQUE));

            return false;
        }
    }

    private boolean processarPagamento(Pedido pedido) {
        log.info("Processando pagamento para pedido ID: {}", pedido.getId());

        try {
            pedido.atualizarStatus(Pedido.StatusPedido.AGUARDANDO_PAGAMENTO);
            pedidoGateway.salvar(pedido);

            PagamentoDto pagamento = PagamentoDto.builder()
                    .pedidoId(pedido.getId())
                    .valor(pedido.getValorTotal())
                    .numeroCartao("****") // Dados vindos do pedido receiver
                    .build();

            // Simular processamento de pagamento (mock)
            boolean aprovado = pagamentoServiceClient.processarPagamento(pagamento);

            if (aprovado) {
                log.info("Pagamento aprovado para pedido ID: {}", pedido.getId());
            } else {
                log.warn("Pagamento negado para pedido ID: {}", pedido.getId());
            }

            return aprovado;

        } catch (Exception e) {
            log.error("Erro ao processar pagamento para pedido {}: {}", pedido.getId(), e.getMessage());
            return false;
        }
    }

    private void confirmarEstoque(Pedido pedido) {
        log.info("Confirmando estoque para pedido ID: {}", pedido.getId());

        try {
            for (Pedido.ItemPedido item : pedido.getItens()) {
                ReservaEstoqueDto confirmacao = ReservaEstoqueDto.builder()
                        .produtoSku(item.getProdutoSku())
                        .quantidade(item.getQuantidade())
                        .pedidoId(pedido.getId().toString())
                        .build();

                estoqueServiceClient.confirmarReserva(confirmacao);
                item.atualizarStatus(Pedido.ItemPedido.StatusItemPedido.PROCESSADO);
            }

            pedidoGateway.salvar(pedido);

        } catch (Exception e) {
            log.error("Erro ao confirmar estoque para pedido {}: {}", pedido.getId(), e.getMessage());
            throw new RuntimeException("Erro ao confirmar estoque", e);
        }
    }

    private void liberarEstoqueEFinalizarSemCredito(Pedido pedido) {
        log.info("Liberando estoque e finalizando pedido sem crédito. ID: {}", pedido.getId());

        try {
            // Liberar estoque reservado
            for (Pedido.ItemPedido item : pedido.getItens()) {
                if (Pedido.ItemPedido.StatusItemPedido.ESTOQUE_RESERVADO.equals(item.getStatus())) {
                    ReservaEstoqueDto liberacao = ReservaEstoqueDto.builder()
                            .produtoSku(item.getProdutoSku())
                            .quantidade(item.getQuantidade())
                            .pedidoId(pedido.getId().toString())
                            .build();

                    estoqueServiceClient.liberarReserva(liberacao);
                    item.atualizarStatus(Pedido.ItemPedido.StatusItemPedido.CANCELADO);
                }
            }
        } catch (Exception e) {
            log.error("Erro ao liberar estoque para pedido {}: {}", pedido.getId(), e.getMessage());
        }

        pedido.atualizarStatusComMotivo(Pedido.StatusPedido.FECHADO_SEM_CREDITO, "Pagamento negado");
        pedidoGateway.salvar(pedido);
        publicarEvento("PEDIDO_FECHADO_SEM_CREDITO", pedido);
    }

    private void finalizarPedidoSemEstoque(Pedido pedido) {
        log.info("Finalizando pedido sem estoque. ID: {}", pedido.getId());

        pedido.atualizarStatusComMotivo(Pedido.StatusPedido.FECHADO_SEM_ESTOQUE, "Estoque insuficiente");
        pedidoGateway.salvar(pedido);
        publicarEvento("PEDIDO_FECHADO_SEM_ESTOQUE", pedido);
    }

    private void finalizarPedidoComSucesso(Pedido pedido) {
        log.info("Finalizando pedido com sucesso. ID: {}", pedido.getId());

        pedido.atualizarStatus(Pedido.StatusPedido.FECHADO_COM_SUCESSO);
        pedidoGateway.salvar(pedido);
        publicarEvento("PEDIDO_FECHADO_COM_SUCESSO", pedido);
    }

    private void finalizarPedidoComErro(Pedido pedido, String motivoErro) {
        log.error("Finalizando pedido com erro. ID: {}, Motivo: {}", pedido.getId(), motivoErro);

        pedido.atualizarStatusComMotivo(Pedido.StatusPedido.ERRO_PROCESSAMENTO, motivoErro);
        pedidoGateway.salvar(pedido);
        publicarEvento("PEDIDO_ERRO_PROCESSAMENTO", pedido);
    }

    public Pedido buscarPedidoPorId(Long id) {
        return pedidoGateway.buscarPorId(id)
                .orElseThrow(() -> new PedidoNaoEncontradoException("Pedido não encontrado: " + id));
    }

    public List<Pedido> buscarPedidosPorCliente(Long clienteId) {
        return pedidoGateway.buscarPorClienteId(clienteId);
    }

    public List<Pedido> buscarPedidosPorStatus(Pedido.StatusPedido status) {
        return pedidoGateway.buscarPorStatus(status);
    }
    public Pedido buscarPorPedidoReceiverId(String pedidoReceiverId) {
        return pedidoGateway.buscarPorPedidoReceiverId(pedidoReceiverId)
                .orElse(null);
    }

    private void publicarEvento(String tipoEvento, Pedido pedido) {
        try {
            PedidoStatusEvent evento = PedidoStatusEvent.builder()
                    .tipoEvento(tipoEvento)
                    .pedidoId(pedido.getId())
                    .pedidoReceiverId(pedido.getPedidoReceiverId())
                    .clienteId(pedido.getClienteId())
                    .status(pedido.getStatus().name())
                    .valorTotal(pedido.getValorTotal())
                    .quantidadeItens(pedido.getQuantidadeTotalItens())
                    .motivoCancelamento(pedido.getMotivoCancelamento())
                    .timestamp(System.currentTimeMillis())
                    .build();

            kafkaTemplate.send(PEDIDO_TOPIC, evento);
            log.debug("Evento Kafka publicado: {}", evento);

        } catch (Exception e) {
            log.error("Erro ao publicar evento Kafka: {}", e.getMessage(), e);
        }
    }

    @lombok.Data
    @lombok.Builder
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    public static class PedidoStatusEvent {
        private String tipoEvento;
        private Long pedidoId;
        private String pedidoReceiverId;
        private Long clienteId;
        private String status;
        private BigDecimal valorTotal;
        private Integer quantidadeItens;
        private String motivoCancelamento;
        private Long timestamp;
    }
}
