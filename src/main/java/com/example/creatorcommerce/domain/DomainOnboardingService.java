package com.example.creatorcommerce.domain;

import com.example.creatorcommerce.infrai.InfraiClient;
import java.io.IOException;
import java.util.List;

public final class DomainOnboardingService {
    private final InfraiClient client;

    public DomainOnboardingService(InfraiClient client) { this.client = client; }

    public OnboardingResult onboard(String domain, String spf, String dkimName, String dkimTarget, String dmarc) throws IOException, InterruptedException {
        String mailCheck = client.emailDomainVerify(domain);
        String dnsCheck = client.dnsDomainVerify(domain);
        String zoneId = InfraiClient.value(dnsCheck, "zone_id");
        if (zoneId.isBlank()) throw new IOException("domain verification did not return zone_id");
        client.dnsRecordUpsert(zoneId, "TXT", domain, spf);
        client.dnsRecordUpsert(zoneId, "CNAME", dkimName, dkimTarget);
        client.dnsRecordUpsert(zoneId, "TXT", "_dmarc." + domain, dmarc);
        String verified = client.emailDomainVerify(domain);
        String status = InfraiClient.verificationStatus(verified);
        return new OnboardingResult(domain, zoneId, status, List.of(mailCheck, dnsCheck));
    }

    public static Decision decide(String domain) {
        if (domain == null || domain.isBlank()) return Decision.REJECT;
        return Decision.PUBLISH;
    }

    public enum Decision { PUBLISH, REJECT }
    public record OnboardingResult(String domain, String zoneId, String status, List<String> checks) {}
}
