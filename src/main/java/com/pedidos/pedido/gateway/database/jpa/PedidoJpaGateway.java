package com.pedidos.pedido.gateway.database.jpa;

import com.pedidos.pedido.domain.Pedido;
import com.pedidos.pedido.exception.ErroAoAcessarRepositorioException;
import com.pedidos.pedido.gateway.PedidoGateway;
import com.pedidos.pedido.gateway.database.jpa.entity.ItemPedidoEntity;
import com.pedidos.pedido.gateway.database.jpa.entity.PedidoEntity;
import com.pedidos.pedido.gateway.database.jpa.repository.PedidoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class PedidoJpaGateway implements PedidoGateway {

    private final PedidoRepository pedidoRepository;

    @Override
    public Pedido salvar(Pedido pedido) {
        try {
            PedidoEntity entity = toEntity(pedido);
            PedidoEntity entitySalva = pedidoRepository.save(entity);
            return toDomain(entitySalva);
        } catch (Exception e) {
            throw new ErroAoAcessarRepositorioException("Erro ao salvar pedido", e);
        }
    }

    @Override
    public Optional<Pedido> buscarPorId(Long id) {
        try {
            return pedidoRepository.findByIdWithItens(id)
                    .map(this::toDomain);
        } catch (Exception e) {
            throw new ErroAoAcessarRepositorioException("Erro ao buscar pedido por ID", e);
        }
    }

    @Override
    public Optional<Pedido> buscarPorPedidoReceiverId(String pedidoReceiverId) {
        try {
            return pedidoRepository.findByPedidoReceiverId(pedidoReceiverId)
                    .map(this::toDomain);
        } catch (Exception e) {
            throw new ErroAoAcessarRepositorioException("Erro ao buscar pedido por receiver ID", e);
        }
    }

    @Override
    public List<Pedido> buscarPorClienteId(Long clienteId) {
        try {
            return pedidoRepository.findByClienteIdOrderByCreatedAtDesc(clienteId)
                    .stream()
                    .map(this::toDomain)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            throw new ErroAoAcessarRepositorioException("Erro ao buscar pedidos por cliente", e);
        }
    }

    @Override
    public List<Pedido> buscarPorStatus(Pedido.StatusPedido status) {
        try {
            return pedidoRepository.findByStatusOrderByCreatedAtDesc(status)
                    .stream()
                    .map(this::toDomain)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            throw new ErroAoAcessarRepositorioException("Erro ao buscar pedidos por status", e);
        }
    }

    @Override
    public List<Pedido> buscarPorPeriodo(LocalDateTime inicio, LocalDateTime fim) {
        try {
            return pedidoRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(inicio, fim)
                    .stream()
                    .map(this::toDomain)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            throw new ErroAoAcessarRepositorioException("Erro ao buscar pedidos por período", e);
        }
    }

    @Override
    public List<Pedido> buscarTodos() {
        try {
            return pedidoRepository.findAllByOrderByCreatedAtDesc()
                    .stream()
                    .map(this::toDomain)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            throw new ErroAoAcessarRepositorioException("Erro ao buscar todos os pedidos", e);
        }
    }

    @Override
    public void deletar(Long id) {
        try {
            pedidoRepository.deleteById(id);
        } catch (Exception e) {
            throw new ErroAoAcessarRepositorioException("Erro ao deletar pedido", e);
        }
    }

    @Override
    public long contarPorStatus(Pedido.StatusPedido status) {
        try {
            return pedidoRepository.countByStatus(status);
        } catch (Exception e) {
            throw new ErroAoAcessarRepositorioException("Erro ao contar pedidos por status", e);
        }
    }

    private PedidoEntity toEntity(Pedido pedido) {
        PedidoEntity entity = new PedidoEntity();
        entity.setId(pedido.getId());
        entity.setPedidoReceiverId(pedido.getPedidoReceiverId());
        entity.setClienteId(pedido.getClienteId());
        entity.setStatus(pedido.getStatus());
        entity.setValorTotal(pedido.getValorTotal());
        entity.setObservacoes(pedido.getObservacoes());
        entity.setMotivoCancelamento(pedido.getMotivoCancelamento());
        entity.setCreatedAt(pedido.getCreatedAt());
        entity.setUpdatedAt(pedido.getUpdatedAt());

        if (pedido.getItens() != null) {
            List<ItemPedidoEntity> itensEntity = pedido.getItens().stream()
                    .map(item -> toItemEntity(item, entity))
                    .collect(Collectors.toList());
            entity.setItens(itensEntity);
        }

        return entity;
    }

    private ItemPedidoEntity toItemEntity(Pedido.ItemPedido item, PedidoEntity pedidoEntity) {
        ItemPedidoEntity entity = new ItemPedidoEntity();
        entity.setId(item.getId());
        entity.setProdutoSku(item.getProdutoSku());
        entity.setQuantidade(item.getQuantidade());
        entity.setPrecoUnitario(item.getPrecoUnitario());
        entity.setStatus(item.getStatus());
        entity.setCreatedAt(item.getCreatedAt());
        entity.setPedido(pedidoEntity);
        return entity;
    }

    private Pedido toDomain(PedidoEntity entity) {
        Pedido pedido = new Pedido();
        pedido.setId(entity.getId());
        pedido.setPedidoReceiverId(entity.getPedidoReceiverId());
        pedido.setClienteId(entity.getClienteId());
        pedido.setStatus(entity.getStatus());
        pedido.setValorTotal(entity.getValorTotal());
        pedido.setObservacoes(entity.getObservacoes());
        pedido.setMotivoCancelamento(entity.getMotivoCancelamento());
        pedido.setCreatedAt(entity.getCreatedAt());
        pedido.setUpdatedAt(entity.getUpdatedAt());

        if (entity.getItens() != null) {
            List<Pedido.ItemPedido> itens = entity.getItens().stream()
                    .map(this::toItemDomain)
                    .collect(Collectors.toList());
            pedido.setItens(itens);
        }

        return pedido;
    }

    private Pedido.ItemPedido toItemDomain(ItemPedidoEntity entity) {
        Pedido.ItemPedido item = new Pedido.ItemPedido();
        item.setId(entity.getId());
        item.setProdutoSku(entity.getProdutoSku());
        item.setQuantidade(entity.getQuantidade());
        item.setPrecoUnitario(entity.getPrecoUnitario());
        item.setStatus(entity.getStatus());
        item.setCreatedAt(entity.getCreatedAt());
        return item;
    }
}