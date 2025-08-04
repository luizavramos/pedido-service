CREATE TABLE tb_item_pedido (
    id BIGSERIAL PRIMARY KEY,
    pedido_id BIGINT NOT NULL,
    produto_sku VARCHAR(50) NOT NULL,
    quantidade INTEGER NOT NULL,
    preco_unitario DECIMAL(10,2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_item_pedido FOREIGN KEY (pedido_id) REFERENCES tb_pedido(id) ON DELETE CASCADE
);

CREATE INDEX idx_item_pedido_pedido_id ON tb_item_pedido(pedido_id);
CREATE INDEX idx_item_pedido_produto_sku ON tb_item_pedido(produto_sku);
CREATE INDEX idx_item_pedido_status ON tb_item_pedido(status);

COMMENT ON TABLE tb_item_pedido IS 'Itens dos pedidos com controle individual de status';
COMMENT ON COLUMN tb_item_pedido.status IS 'Status do processamento do item (estoque, etc.)';
