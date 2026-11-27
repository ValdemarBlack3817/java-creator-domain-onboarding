package com.example.creatorcommerce;

import com.example.creatorcommerce.content.ContentPipeline;
import com.example.creatorcommerce.domain.DomainOnboardingService;
import com.example.creatorcommerce.infrai.InfraiClient;

public final class CreatorCommerceDemo {
    public static void main(String[] args) throws Exception {
        String domain = System.getenv().getOrDefault("CREATOR_DOMAIN", "mail.creator.example");
        String recipient = System.getenv("CREATOR_RECIPIENT");
        if (recipient == null || recipient.isBlank()) throw new IllegalArgumentException("CREATOR_RECIPIENT is required");
        DomainOnboardingService onboarding = new DomainOnboardingService(new InfraiClient());
        if (DomainOnboardingService.decide(domain) != DomainOnboardingService.Decision.PUBLISH) throw new IllegalArgumentException("domain is required");
        var result = onboarding.onboard(domain, "v=spf1 include:send.infrai.cc ~all", "selector._domainkey." + domain, "selector.dkim.infrai.cc", "v=DMARC1; p=quarantine");
        ContentPipeline pipeline = new ContentPipeline();
        var asset = pipeline.process(new ContentPipeline.DigitalAsset("lesson-42", "Risk controls for creators", 2048));
        var update = pipeline.update(asset, recipient);
        String sent = new InfraiClient().emailSend(update.email(), update.subject(), "Asset state: " + update.assetState());
        System.out.println("domain=" + result.domain() + " verification=" + result.status() + " message=" + InfraiClient.value(sent, "message_id"));
    }
}
