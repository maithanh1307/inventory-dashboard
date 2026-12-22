package com.vehicle.inventory.common.exception;

public class InvalidFilterException extends ApiException {

    public InvalidFilterException(String message) {
        super(ErrorCode.INVALID_FILTER, message);
    }
}