package com.example.demo.dto;

import java.time.LocalDate;

public record CardDetails(
        String cardholderName,
        String cardNumber,
        LocalDate expiryDate,
        String cardTier,
        String cvv,
        Integer creditLimit,
        boolean active
) {
}
