package com.iams.infrastructure.inmemory;

import com.iams.application.port.UserRoleLookup;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryUserRoleLookupTest {

    @Test
    void reportsSeededEmployeeAndAdminRolesAndUnknownUsers() {
        InMemoryEmployeeRepository users = new InMemoryEmployeeRepository();

        assertEquals(
                UserRoleLookup.Role.EMPLOYEE,
                users.findRoleByUserId(42).orElseThrow()
        );
        assertEquals(
                UserRoleLookup.Role.ADMIN,
                users.findRoleByUserId(100).orElseThrow()
        );
        assertEquals(
                UserRoleLookup.Role.IT_ASSET_MANAGER,
                users.findRoleByUserId(200).orElseThrow()
        );
        assertTrue(users.findRoleByUserId(999).isEmpty());
        assertTrue(users.findEmployeeById(100).isEmpty());
    }
}
