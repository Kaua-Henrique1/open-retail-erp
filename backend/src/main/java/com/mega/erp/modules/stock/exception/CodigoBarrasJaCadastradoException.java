package com.mega.erp.modules.stock.exception;

public class CodigoBarrasJaCadastradoException extends RuntimeException {

    public CodigoBarrasJaCadastradoException(Throwable cause) {
        super("O código de barras já está cadastrado", cause);
    }
}
