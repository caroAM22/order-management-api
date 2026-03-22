package com.canals.ordermanagement.domain.model.error;

public class NoWarehouseAvailableException extends RuntimeException {

    public NoWarehouseAvailableException(String message) {
        super(message);
    }
}
