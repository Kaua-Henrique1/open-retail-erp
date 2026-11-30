package com.mega.erp.infra.security.exception;

public class EmailJaCadastradoException extends RuntimeException {

    public EmailJaCadastradoException() {
        super("Já existe um utilizador cadastrado com este e-mail");
    }

    public EmailJaCadastradoException(Throwable cause) {
        super("Já existe um utilizador cadastrado com este e-mail", cause);
    }
}
