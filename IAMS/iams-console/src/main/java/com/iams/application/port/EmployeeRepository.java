package com.iams.application.port;

import com.iams.domain.model.Employee;

import java.util.Optional;

public interface EmployeeRepository {

    Optional<Employee> findEmployeeById(int employeeId);
}
