package com.vehicle.inventory.common.exception;



public class BusinessRuleViolationException extends ApiException {

    public BusinessRuleViolationException(String message) {
        super(ErrorCode.BUSINESS_RULE_VIOLATION, message);
    }
}
