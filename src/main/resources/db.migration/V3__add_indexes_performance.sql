-- Índices compostos para consultas frequentes
CREATE INDEX idx_pedido_cliente_status ON tb_pedido(cliente_id, status);
CREATE INDEX idx_pedido_status_created_at ON tb_pedido(status, created_at DESC);
CREATE INDEX idx_item_pedido_sku_status ON tb_item_pedido(produto_sku, status);

-- Índice para consultas por período
CREATE INDEX idx_pedido_created_at_desc ON tb_pedido(created_at DESC);

COMMENT ON INDEX idx_pedido_cliente_status IS 'Otimiza consultas de pedidos por cliente e status';
COMMENT ON INDEX idx_pedido_status_created_at IS 'Otimiza listagens de pedidos por status ordenadas por data';
