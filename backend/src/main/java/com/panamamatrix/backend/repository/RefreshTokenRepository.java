package com.panamamatrix.backend.repository;

import com.panamamatrix.backend.entity.RefreshTokenEntity;
import com.panamamatrix.backend.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, Long> {
    Optional<RefreshTokenEntity> findByTokenHash(String tokenHash);
    void deleteByUser(UserEntity user);
}
