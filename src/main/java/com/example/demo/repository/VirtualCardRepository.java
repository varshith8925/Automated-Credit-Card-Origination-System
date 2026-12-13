package com.example.demo.repository;

import com.example.demo.entity.VirtualCard;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface VirtualCardRepository extends JpaRepository<VirtualCard, Long> {

    boolean existsByCardNumber(String cardNumber);
    Optional<VirtualCard> findByApplication_Id(Long applicationId);
    boolean existsByApplication_EmailIgnoreCase(String email);
    Optional<VirtualCard> findFirstByApplication_EmailIgnoreCaseAndApplication_CreatedAtGreaterThanEqualOrderByApplication_CreatedAtAsc(
            String email, Instant createdAt);
}