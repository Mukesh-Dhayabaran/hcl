package com.iams.infrastructure.inmemory;

import com.iams.application.port.WorkflowCoordinator;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("in-memory")
public class InMemoryWorkflowCoordinator implements WorkflowCoordinator {

    @Override
    public synchronized <T> T execute(WorkflowOperation<T> operation) {
        return operation.execute();
    }
}
