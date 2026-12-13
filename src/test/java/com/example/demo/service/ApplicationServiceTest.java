package com.example.demo.service;

import com.example.demo.dto.ApplicationRequest;
import com.example.demo.dto.ApplicationResponse;
import com.example.demo.entity.Application;
import com.example.demo.entity.VirtualCard;
import com.example.demo.enums.ApplicationStatus;
import com.example.demo.enums.CardTier;
import com.example.demo.exception.DuplicateApplicationException;
import com.example.demo.repository.ApplicationRepository;
import com.example.demo.repository.VirtualCardRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private VirtualCardRepository virtualCardRepository;
    @Spy
    private EligibilityService eligibilityService;
    @Spy
    private CardGenerator cardGenerator;
    @InjectMocks
    private ApplicationService applicationService;

    private ApplicationRequest request(int income, int score) {
        return new ApplicationRequest("John Doe", "john@example.com", "ab123456",
                BigDecimal.valueOf(income), score);
    }

    private void stubApplicationSave() {
        when(applicationRepository.saveAndFlush(any(Application.class))).thenAnswer(invocation -> {
            Application application = invocation.getArgument(0);
            application.setId(1L);
            return application;
        });
    }

    private void stubCardSave() {
        when(virtualCardRepository.save(any(VirtualCard.class))).thenAnswer(invocation -> {
            VirtualCard card = invocation.getArgument(0);
            card.setId(101L);
            return card;
        });
    }

    @Test
    void approvesAndIssuesPremiumCard() {
        stubApplicationSave();
        stubCardSave();

        ApplicationResponse response = applicationService.apply(request(90000, 750));

        assertEquals(ApplicationStatus.APPROVED, response.status());
        assertEquals(101L, response.cardId());
        assertEquals(CardTier.PREMIUM, response.cardTier());
        assertEquals(10000, response.creditLimit());
    }

    @Test
    void approvesAndIssuesStandardCard() {
        stubApplicationSave();
        stubCardSave();

        ApplicationResponse response = applicationService.apply(request(50000, 700));

        assertEquals(CardTier.STANDARD, response.cardTier());
        assertEquals(3000, response.creditLimit());
    }

    @Test
    void rejectsWithoutIssuingCard() {
        when(virtualCardRepository.existsByApplication_EmailIgnoreCase("john@example.com")).thenReturn(false);
        stubApplicationSave();

        ApplicationResponse response = applicationService.apply(request(90000, 500));

        assertEquals(ApplicationStatus.REJECTED, response.status());
        assertNotNull(response.rejectionReason());
        assertNull(response.cardId());
        verify(virtualCardRepository).existsByApplication_EmailIgnoreCase("john@example.com");
        verify(virtualCardRepository, never()).save(any(VirtualCard.class));
    }

    @Test
    void blocksDuplicateApprovedApplication() {
        when(virtualCardRepository.existsByApplication_EmailIgnoreCase("john@example.com")).thenReturn(false);
        when(applicationRepository.existsByNationalIdAndStatus("AB123456", ApplicationStatus.APPROVED))
                .thenReturn(true);

        assertThrows(DuplicateApplicationException.class,
                () -> applicationService.apply(request(90000, 750)));

        verify(applicationRepository, never()).saveAndFlush(any());
        verify(virtualCardRepository).existsByApplication_EmailIgnoreCase("john@example.com");
        verify(virtualCardRepository, never()).save(any(VirtualCard.class));
    }

    @Test
    void blocksIssuingAnotherCardForTheSameEmail() {
        when(virtualCardRepository.existsByApplication_EmailIgnoreCase("john@example.com")).thenReturn(true);

        assertThrows(DuplicateApplicationException.class,
                () -> applicationService.apply(request(90000, 750)));

        verify(applicationRepository, never()).saveAndFlush(any());
        verify(virtualCardRepository).existsByApplication_EmailIgnoreCase("john@example.com");
        verify(virtualCardRepository, never()).save(any(VirtualCard.class));
    }
}