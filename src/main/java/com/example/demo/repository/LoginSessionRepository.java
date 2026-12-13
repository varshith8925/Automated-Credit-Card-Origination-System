package com.example.demo.repository;

import com.example.demo.entity.LoginSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.time.Instant;
import java.util.Optional;

public interface LoginSessionRepository extends JpaRepository<LoginSession, String> {
    @EntityGraph(attributePaths = "account")
    Optional<LoginSession> findByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);
}
