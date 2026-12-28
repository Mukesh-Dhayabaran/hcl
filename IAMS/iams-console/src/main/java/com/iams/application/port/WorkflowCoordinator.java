package com.iams.application.port;

public interface WorkflowCoordinator {

    <T> T execute(WorkflowOperation<T> operation);

    @FunctionalInterface
    interface WorkflowOperation<T> {
        T execute();
    }
}
