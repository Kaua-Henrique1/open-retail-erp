package com.mega.erp.modules.stock.exception;

import com.mega.erp.infra.exception.BadRequestException;

public class XmlInvalidoException extends BadRequestException {

    public XmlInvalidoException(String message) {
        super(message);
    }

    public XmlInvalidoException(String message, Throwable cause) {
        super(message, cause);
    }
}
