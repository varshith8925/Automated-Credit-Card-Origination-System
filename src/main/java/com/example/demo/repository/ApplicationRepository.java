package com.example.demo.repository;

import com.example.demo.entity.Application;
import com.example.demo.enums.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    boolean existsByNationalIdAndStatus(String nationalId, ApplicationStatus status);
    List<Application> findByEmailIgnoreCaseAndCreatedAtGreaterThanEqualOrderByCreatedAtDesc(
            String email, Instant createdAt);
}