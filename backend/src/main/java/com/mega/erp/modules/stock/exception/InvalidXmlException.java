package com.mega.erp.modules.stock.exception;

import com.mega.erp.infra.exception.BadRequestException;

public class InvalidXmlException extends BadRequestException {

    public InvalidXmlException(String message) {
        super(message);
    }

    public InvalidXmlException(String message, Throwable cause) {
        super(message, cause);
    }
}
