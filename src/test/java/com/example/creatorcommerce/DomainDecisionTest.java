package com.example.creatorcommerce;

import com.example.creatorcommerce.domain.DomainOnboardingService;

public final class DomainDecisionTest {
    public static void main(String[] args) {
        require(DomainOnboardingService.decide("mail.creator.example") == DomainOnboardingService.Decision.PUBLISH);
        require(DomainOnboardingService.decide("") == DomainOnboardingService.Decision.REJECT);
        System.out.println("domain decision: publish SPF, DKIM, and DMARC");
    }

    private static void require(boolean condition) {
        if (!condition) throw new AssertionError("domain decision mismatch");
    }
}
