package com.pedidos.pedido.exception;

public class PedidoNaoEncontradoException extends SystemBaseException {
    private static final long serialVersionUID = 1L;

    public PedidoNaoEncontradoException(String message) {
        super(message);
    }
}
