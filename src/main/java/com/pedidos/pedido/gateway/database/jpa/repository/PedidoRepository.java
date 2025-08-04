package com.pedidos.pedido.gateway.database.jpa.repository;

import com.pedidos.pedido.domain.Pedido;
import com.pedidos.pedido.gateway.database.jpa.entity.PedidoEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PedidoRepository extends JpaRepository<PedidoEntity, Long> {

    Optional<PedidoEntity> findByPedidoReceiverId(String pedidoReceiverId);

    List<PedidoEntity> findByClienteIdOrderByCreatedAtDesc(Long clienteId);

    List<PedidoEntity> findByStatusOrderByCreatedAtDesc(Pedido.StatusPedido status);

    List<PedidoEntity> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime inicio, LocalDateTime fim);

    List<PedidoEntity> findAllByOrderByCreatedAtDesc();

    long countByStatus(Pedido.StatusPedido status);

    @Query("SELECT p FROM PedidoEntity p LEFT JOIN FETCH p.itens WHERE p.id = :id")
    Optional<PedidoEntity> findByIdWithItens(@Param("id") Long id);
}