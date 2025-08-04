package com.pedidos.pedido.usecase;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class PedidoEventListener {

    private final ProcessarPedidoUsecase processarPedidoUsecase;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "pedido-events", groupId = "pedido-service-group")
    public void processarEventoPedido(@Payload Map<String, Object> evento,
                                      @Header(KafkaHeaders.RECEIVED_KEY) String key,
                                      @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
                                      Acknowledgment ack) {
        try {
            log.info("Recebido evento de pedido: {} - Chave: {}", topic, key);
            log.debug("Dados do evento: {}", evento);

            if ("PEDIDO_RECEBIDO".equals(key)) {
                processarNovoPedido(evento);
            } else {
                log.warn("Tipo de evento não reconhecido: {}", key);
            }

            ack.acknowledge();

        } catch (Exception e) {
            log.error("Erro ao processar evento de pedido: {}", e.getMessage(), e);
        }
    }

    @Async("pedidoProcessorExecutor")
    private void processarNovoPedido(Map<String, Object> evento) {
        try {
            log.info("Processando novo pedido recebido");

            // Extrair dados do evento
            String pedidoReceiverId = extrairString(evento, "pedidoId");
            Long clienteId = extrairLong(evento, "clienteId");
            BigDecimal valorTotal = extrairBigDecimal(evento, "valorTotal");

            // Verificar se o pedido já foi processado (idempotência)
            if (pedidoJaProcessado(pedidoReceiverId)) {
                log.info("Pedido {} já foi processado anteriormente. Ignorando evento duplicado.",
                        pedidoReceiverId);
                return;
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> itensData = (List<Map<String, Object>>) evento.get("itens");

            if (itensData == null || itensData.isEmpty()) {
                log.error("Evento de pedido sem itens. PedidoReceiverId: {}", pedidoReceiverId);
                return;
            }

            List<com.pedidos.pedido.domain.Pedido.ItemPedido> itens = itensData.stream()
                    .map(this::mapearItemPedido)
                    .toList();

            String observacoes = extrairString(evento, "observacoes");

            com.pedidos.pedido.domain.Pedido pedido = processarPedidoUsecase.criarPedido(
                    pedidoReceiverId, clienteId, itens, valorTotal);

            if (observacoes != null && !observacoes.trim().isEmpty()) {
                pedido.setObservacoes(observacoes);
            }

            log.info("Pedido criado com sucesso. ID: {}, PedidoReceiverId: {}",
                    pedido.getId(), pedidoReceiverId);

            processarPedidoUsecase.processarPedido(pedido.getId());

        } catch (Exception e) {
            log.error("Erro ao processar novo pedido: {}", e.getMessage(), e);
            throw new RuntimeException("Erro ao processar novo pedido", e);
        }
    }


    private void processarAtualizacaoPedido(Map<String, Object> evento) {
        try {
            log.info("Processando atualização de pedido");

            String pedidoReceiverId = extrairString(evento, "pedidoId");
            String novoStatus = extrairString(evento, "status");

            log.info("Atualização recebida para pedido {} - Novo Status: {}",
                    pedidoReceiverId, novoStatus);

            // TODO: Implementar lógica de atualização se necessário
            // Por enquanto apenas loggar

        } catch (Exception e) {
            log.error("Erro ao processar atualização de pedido: {}", e.getMessage(), e);
        }
    }


    private void processarCancelamentoPedido(Map<String, Object> evento) {
        try {
            log.info("Processando cancelamento de pedido");

            String pedidoReceiverId = extrairString(evento, "pedidoId");
            String motivoCancelamento = extrairString(evento, "motivo");

            log.info("Cancelamento recebido para pedido {} - Motivo: {}",
                    pedidoReceiverId, motivoCancelamento);


        } catch (Exception e) {
            log.error("Erro ao processar cancelamento de pedido: {}", e.getMessage(), e);
        }
    }


    private boolean pedidoJaProcessado(String pedidoReceiverId) {
        try {
            return processarPedidoUsecase.buscarPorPedidoReceiverId(pedidoReceiverId) != null;
        } catch (Exception e) {
            // Se der erro na busca, assumir que não foi processado
            log.debug("Erro ao verificar se pedido já foi processado: {}", e.getMessage());
            return false;
        }
    }


    private com.pedidos.pedido.domain.Pedido.ItemPedido mapearItemPedido(Map<String, Object> itemData) {
        try {
            String produtoSku = extrairString(itemData, "produtoSku");
            Integer quantidade = extrairInteger(itemData, "quantidade");
            BigDecimal precoUnitario = extrairBigDecimal(itemData, "precoUnitario");

            if (produtoSku == null || produtoSku.trim().isEmpty()) {
                throw new IllegalArgumentException("SKU do produto é obrigatório");
            }
            if (quantidade == null || quantidade <= 0) {
                throw new IllegalArgumentException("Quantidade deve ser maior que zero");
            }
            if (precoUnitario == null || precoUnitario.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Preço unitário deve ser maior que zero");
            }

            return new com.pedidos.pedido.domain.Pedido.ItemPedido(produtoSku, quantidade, precoUnitario);

        } catch (Exception e) {
            log.error("Erro ao mapear item do pedido: {}", e.getMessage(), e);
            throw new RuntimeException("Erro ao mapear item do pedido", e);
        }
    }
    private String extrairString(Map<String, Object> dados, String chave) {
        Object valor = dados.get(chave);
        return valor != null ? valor.toString() : null;
    }

    private Long extrairLong(Map<String, Object> dados, String chave) {
        Object valor = dados.get(chave);
        if (valor == null) {
            return null;
        }

        if (valor instanceof Number) {
            return ((Number) valor).longValue();
        }

        try {
            return Long.parseLong(valor.toString());
        } catch (NumberFormatException e) {
            log.warn("Não foi possível converter {} para Long: {}", chave, valor);
            return null;
        }
    }


    private Integer extrairInteger(Map<String, Object> dados, String chave) {
        Object valor = dados.get(chave);
        if (valor == null) {
            return null;
        }

        if (valor instanceof Number) {
            return ((Number) valor).intValue();
        }

        try {
            return Integer.parseInt(valor.toString());
        } catch (NumberFormatException e) {
            log.warn("Não foi possível converter {} para Integer: {}", chave, valor);
            return null;
        }
    }

    private BigDecimal extrairBigDecimal(Map<String, Object> dados, String chave) {
        Object valor = dados.get(chave);
        if (valor == null) {
            return null;
        }

        try {
            return new BigDecimal(valor.toString());
        } catch (NumberFormatException e) {
            log.warn("Não foi possível converter {} para BigDecimal: {}", chave, valor);
            return null;
        }
    }

}
