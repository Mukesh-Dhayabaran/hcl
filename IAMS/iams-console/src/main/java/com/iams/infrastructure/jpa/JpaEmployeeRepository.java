package com.iams.infrastructure.jpa;

import com.iams.application.port.EmployeeRepository;
import com.iams.application.port.UserRoleLookup;
import com.iams.domain.model.Employee;
import com.iams.infrastructure.jpa.repository.SpringDataAppUserRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
@Profile("mysql")
@Transactional(readOnly = true)
public class JpaEmployeeRepository
        implements EmployeeRepository, UserRoleLookup {

    private final SpringDataAppUserRepository repository;

    public JpaEmployeeRepository(SpringDataAppUserRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Employee> findEmployeeById(int employeeId) {
        return repository.findByIdAndRole((long) employeeId, "EMPLOYEE")
                .map(user -> {
                    int checkedId = Math.toIntExact(user.getId());
                    if (!"EMPLOYEE".equals(user.getRole())) {
                        throw new IllegalStateException(
                                "Employee repository returned a non-employee user."
                        );
                    }
                    return new Employee(
                            checkedId,
                            user.getName(),
                            user.getEmail()
                    );
                });
    }

    @Override
    public Optional<Role> findRoleByUserId(int userId) {
        if (userId <= 0) {
            return Optional.empty();
        }
        return repository.findById((long) userId)
                .map(user -> switch (user.getRole()) {
                    case "EMPLOYEE" -> Role.EMPLOYEE;
                    case "IT_ASSET_MANAGER" -> Role.IT_ASSET_MANAGER;
                    case "ADMIN" -> Role.ADMIN;
                    default -> throw new IllegalStateException(
                            "User repository returned an unsupported role."
                    );
                });
    }
}
