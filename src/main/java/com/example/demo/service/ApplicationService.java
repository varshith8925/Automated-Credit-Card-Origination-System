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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final VirtualCardRepository virtualCardRepository;
    private final EligibilityService eligibilityService;
    private final CardGenerator cardGenerator;

    @Transactional
    public ApplicationResponse apply(ApplicationRequest request) {
        if (virtualCardRepository.existsByApplication_EmailIgnoreCase(request.email().trim())) {
            throw new DuplicateApplicationException("You already have a card linked to this email address.");
        }

        String nationalId = request.nationalId().trim().toUpperCase(Locale.ROOT);

        if (applicationRepository.existsByNationalIdAndStatus(nationalId, ApplicationStatus.APPROVED)) {
            throw new DuplicateApplicationException("An approved application already exists for this nationalId");
        }

        Optional<String> rejectionReason =
                eligibilityService.findRejectionReason(request.creditScore(), request.annualIncome());

        Application application = new Application();
        application.setApplicantName(request.applicantName().trim());
        application.setEmail(request.email().trim());
        application.setNationalId(nationalId);
        application.setAnnualIncome(request.annualIncome());
        application.setCreditScore(request.creditScore());
        application.setStatus(rejectionReason.isPresent() ? ApplicationStatus.REJECTED : ApplicationStatus.APPROVED);
        application.setRejectionReason(rejectionReason.orElse(null));

        Application saved = applicationRepository.saveAndFlush(application);
        log.info("Application {} processed with status {}", saved.getId(), saved.getStatus());

        if (saved.getStatus() == ApplicationStatus.REJECTED) {
            return new ApplicationResponse(saved.getId(), saved.getStatus(), null, null, null,
                    saved.getRejectionReason());
        }

        VirtualCard card = issueCard(saved);
        return new ApplicationResponse(saved.getId(), saved.getStatus(), card.getId(), card.getCardTier(),
                card.getCreditLimit(), null);
    }

    private VirtualCard issueCard(Application application) {
        CardTier tier = eligibilityService.determineTier(application.getAnnualIncome());

        String cardNumber;
        do {
            cardNumber = cardGenerator.cardNumber();
        } while (virtualCardRepository.existsByCardNumber(cardNumber));

        VirtualCard card = new VirtualCard();
        card.setApplication(application);
        card.setCardNumber(cardNumber);
        card.setCvv(cardGenerator.cvv());
        card.setExpiryDate(cardGenerator.expiryDate());
        card.setCardTier(tier);
        card.setCreditLimit(eligibilityService.creditLimitFor(tier));
        return virtualCardRepository.save(card);
    }
}