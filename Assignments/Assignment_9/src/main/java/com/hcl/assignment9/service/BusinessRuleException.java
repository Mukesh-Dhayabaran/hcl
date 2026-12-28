package com.hcl.assignment9.service;

public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException() {
        super("Operation is not permitted by business rules");
    }
}
