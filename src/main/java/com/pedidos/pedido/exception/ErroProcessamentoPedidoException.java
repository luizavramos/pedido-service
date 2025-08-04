package com.pedidos.pedido.exception;

public class ErroProcessamentoPedidoException extends SystemBaseException {
    private static final long serialVersionUID = 1L;

    public ErroProcessamentoPedidoException(String message) {
        super(message);
    }

    public ErroProcessamentoPedidoException(String message, Throwable cause) {
        super(message, cause);
    }
}