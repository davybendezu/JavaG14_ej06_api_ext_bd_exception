package com.demo.sunat.exception;

public class ProviderException extends RuntimeException {

    private final Integer statusCode;

    public ProviderException(String message, Integer statusCode) {
        super(message);
        this.statusCode = statusCode;
    }

    public Integer getStatusCode() {
        return statusCode;
    }
}
