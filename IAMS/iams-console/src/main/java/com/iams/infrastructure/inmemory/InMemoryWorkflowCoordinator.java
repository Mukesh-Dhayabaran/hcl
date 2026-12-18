package com.iams.infrastructure.inmemory;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("in-memory")
public class InMemoryWorkflowCoordinator {

    public synchronized <T> T execute(WorkflowOperation<T> operation) {
        return operation.execute();
    }

    @FunctionalInterface
    public interface WorkflowOperation<T> {
        T execute();
    }
}
