CREATE TABLE tb_pedido (
    id BIGSERIAL PRIMARY KEY,
    pedido_receiver_id VARCHAR(50) NOT NULL UNIQUE,
    cliente_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL,
    valor_total DECIMAL(10,2) NOT NULL,
    observacoes VARCHAR(500),
    motivo_cancelamento VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_pedido_cliente_id ON tb_pedido(cliente_id);
CREATE INDEX idx_pedido_status ON tb_pedido(status);
CREATE INDEX idx_pedido_created_at ON tb_pedido(created_at);
CREATE INDEX idx_pedido_receiver_id ON tb_pedido(pedido_receiver_id);

COMMENT ON TABLE tb_pedido IS 'Tabela principal de pedidos processados';
COMMENT ON COLUMN tb_pedido.pedido_receiver_id IS 'ID único do pedido no receiver service (MongoDB)';
COMMENT ON COLUMN tb_pedido.status IS 'Status atual do pedido no processamento';