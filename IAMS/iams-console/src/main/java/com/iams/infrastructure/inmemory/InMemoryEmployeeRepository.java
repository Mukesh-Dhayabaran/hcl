package com.iams.infrastructure.inmemory;

import com.iams.application.port.EmployeeRepository;
import com.iams.application.port.UserRoleLookup;
import com.iams.domain.model.Admin;
import com.iams.domain.model.Employee;
import com.iams.domain.model.ITAssetManager;
import com.iams.domain.model.User;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Repository
@Profile("in-memory")
public class InMemoryEmployeeRepository
        implements EmployeeRepository, UserRoleLookup {

    private final Map<Integer, User> users = new LinkedHashMap<>();

    public InMemoryEmployeeRepository() {
        addEmployee(1, "Avery Adams", "avery.adams@example.com");
        addEmployee(2, "Blake Bennett", "blake.bennett@example.com");
        addEmployee(3, "Casey Chen", "casey.chen@example.com");
        addEmployee(42, "Jordan Jones", "jordan.jones@example.com");
        users.put(100, new Admin(100, "Alex Admin", "alex.admin@example.com"));
        users.put(200, new ITAssetManager(
                200, "Morgan Manager", "morgan.manager@example.com"
        ));
    }

    @Override
    public Optional<Employee> findEmployeeById(int employeeId) {
        User user = users.get(employeeId);
        return user instanceof Employee employee
                ? Optional.of(employee)
                : Optional.empty();
    }

    @Override
    public Optional<Role> findRoleByUserId(int userId) {
        User user = users.get(userId);
        if (user == null) {
            return Optional.empty();
        }
        if (user instanceof Employee) {
            return Optional.of(Role.EMPLOYEE);
        }
        if (user instanceof ITAssetManager) {
            return Optional.of(Role.IT_ASSET_MANAGER);
        }
        if (user instanceof Admin) {
            return Optional.of(Role.ADMIN);
        }
        return Optional.empty();
    }

    private void addEmployee(int id, String name, String email) {
        users.put(id, new Employee(id, name, email));
    }
}
