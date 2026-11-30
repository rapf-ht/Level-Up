package com.levelup.api.repository;

import com.levelup.api.entities.PasswordResetToken;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    @EntityGraph(attributePaths = {"account"})
    Optional<PasswordResetToken> findByToken(String token);
}
