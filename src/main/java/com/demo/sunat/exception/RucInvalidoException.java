package com.demo.sunat.exception;

public class RucInvalidoException extends RuntimeException {

    private final Integer statusCode;

    public RucInvalidoException(String message, Integer statusCode) {
        super(message);
        this.statusCode = statusCode;
    }

    public Integer getStatusCode() {
        return statusCode;
    }
}
