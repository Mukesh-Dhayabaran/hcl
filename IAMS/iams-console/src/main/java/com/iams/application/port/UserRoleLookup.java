package com.iams.application.port;

import java.util.Optional;

public interface UserRoleLookup {

    enum Role {
        EMPLOYEE,
        IT_ASSET_MANAGER,
        ADMIN
    }

    Optional<Role> findRoleByUserId(int userId);
}
