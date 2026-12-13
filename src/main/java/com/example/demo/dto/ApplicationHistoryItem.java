package com.example.demo.dto;

import java.time.Instant;

public record ApplicationHistoryItem(
        Long applicationId,
        String status,
        Instant submittedAt,
        String rejectionReason,
        CardSummary card
) {
}
