package com.iams.infrastructure.jpa.repository;

import com.iams.infrastructure.jpa.entity.AppUserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataAppUserRepository
        extends JpaRepository<AppUserEntity, Long> {

    Optional<AppUserEntity> findByIdAndRole(Long id, String role);
}
