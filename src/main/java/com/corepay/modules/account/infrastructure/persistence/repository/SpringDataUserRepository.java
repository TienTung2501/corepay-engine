package com.corepay.modules.account.infrastructure.persistence.repository;

import com.corepay.modules.account.infrastructure.persistence.entity.UserJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface SpringDataUserRepository extends JpaRepository<UserJpaEntity, String> {
    Optional<UserJpaEntity> findByUsername(String username);
    boolean existsByUsername(String username);
}