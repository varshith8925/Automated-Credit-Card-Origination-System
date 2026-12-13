package com.example.demo.dto;

import java.time.LocalDate;

public record CardSummary(Long id, String cardTier, Integer creditLimit, boolean active, LocalDate expiryDate) {
}
