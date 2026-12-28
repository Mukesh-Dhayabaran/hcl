package com.hcl.assignment9.service;

import com.hcl.assignment9.api.OperationRequest;
import com.hcl.assignment9.api.OperationResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class OperationService {

    private static final Logger logger = LoggerFactory.getLogger(OperationService.class);

    public OperationResponse process(OperationRequest request) {
        if ("REBUILD".equals(request.operation()) && request.itemCount() > 50) {
            throw new BusinessRuleException();
        }

        logger.info("Operation completed: type={}, itemCount={}", request.operation(), request.itemCount());
        return new OperationResponse(request.operation(), request.itemCount());
    }
}
