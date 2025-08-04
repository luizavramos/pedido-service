package com.pedidos.pedido.exception;

public abstract class SystemBaseException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public SystemBaseException(String message) {
        super(message);
    }

    public SystemBaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
