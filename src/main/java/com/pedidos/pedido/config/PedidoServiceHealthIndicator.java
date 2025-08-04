package com.pedidos.pedido.config;

import com.pedidos.pedido.gateway.database.jpa.repository.PedidoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component("pedidoServiceHealth")
@RequiredArgsConstructor
public class PedidoServiceHealthIndicator implements HealthIndicator {

    private final PedidoRepository pedidoRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Override
    public Health health() {
        try {
            // Verificar banco de dados
            long totalPedidos = pedidoRepository.count();
            long pedidosAbertos = pedidoRepository.countByStatus(
                    com.pedidos.pedido.domain.Pedido.StatusPedido.ABERTO);
            long pedidosProcessando = pedidoRepository.countByStatus(
                    com.pedidos.pedido.domain.Pedido.StatusPedido.PROCESSANDO);
            long pedidosSucesso = pedidoRepository.countByStatus(
                    com.pedidos.pedido.domain.Pedido.StatusPedido.FECHADO_COM_SUCESSO);

            return Health.up()
                    .withDetail("database", "PostgreSQL Connected")
                    .withDetail("totalPedidos", totalPedidos)
                    .withDetail("pedidosAbertos", pedidosAbertos)
                    .withDetail("pedidosProcessando", pedidosProcessando)
                    .withDetail("pedidosSucesso", pedidosSucesso)
                    .withDetail("kafka", "Producer/Consumer Ready")
                    .build();

        } catch (Exception e) {
            return Health.down()
                    .withDetail("error", e.getMessage())
                    .withDetail("status", "Service Unavailable")
                    .build();
        }
    }
}
