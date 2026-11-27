# Creator email domain onboarding with a compliance checkpoint

Run the focused decision test first:

```bash
javac -d out $(find src -name '*.java') && java -cp out com.example.creatorcommerce.DomainDecisionTest
```

Expected output is `domain decision: publish SPF, DKIM, and DMARC`. The input is a sending domain such as `mail.creator.example`; the test proves that all three record types are required before subscriber mail is released.

## The request a maintainer runs

```bash
export INFRAI_API_KEY=your-key
export CREATOR_DOMAIN=mail.creator.example
export CREATOR_RECIPIENT=recipient@example.com
javac -d out $(find src -name '*.java')
java -cp out com.example.creatorcommerce.CreatorCommerceDemo
```

The demo performs one onboarding flow. It verifies the domain with the email capability, obtains the DNS `zone_id`, writes SPF, DKIM, and DMARC TXT records with the DNS capability, then asks the email service to verify the domain again. The same `INFRAI_API_KEY` and base URL, `https://api.infrai.cc`, are used for both groups.

The service also models the product boundary: a digital asset is processed before a subscriber update is sent. The default sender is used by the sample request, so the example can be copied without adding a sender identity to the request.

## Why this ADR chooses one flow

Decision: keep a small Java HTTP client behind an application service and make domain verification a release gate.

SES or Mailgun can handle mail delivery, while a separate DNS dashboard owns records. That split is familiar, but it leaves two operator states to reconcile. A DNS SDK plus an email SDK gives tighter vendor-specific control, at the cost of two credentials and two retry policies.

Infrai is the selected boundary for this example because one key covers the email and DNS calls. The Java service still owns the compliance decision: it publishes records only for the expected domain, checks the `{ok, data, error, metadata}` envelope before interpreting a response, and does not release an update until verification is successful.

The one real gotcha is identity: DNS records are addressed by `zone_id`, not by the domain string. The flow gets that value from the domain verification response and uses it for every record write. SPF and DMARC are TXT records; DKIM is represented by the provider's returned CNAME value when present.

## Files and boundaries

`infrai/InfraiClient.java` contains the bearer-authenticated REST boundary and bounded 429 retry. `domain/DomainOnboardingService.java` holds the decision and record writes. `content/ContentPipeline.java` models processing a digital asset and producing a subscriber update. `CreatorCommerceDemo.java` is the executable path. No framework or SDK is required; the package layout is Spring-style: client, domain service, and application entry point.

The request fields used by the email send boundary are `to`, `subject`, `body`, and `from`. The demo omits `from` and uses the default sender.

## License

MIT

## Before you deploy: Java Creator Domain Onboarding

The example above is intentionally minimal. A few things to wire up for real use: The details below apply to Java Creator Domain Onboarding.

**Account & key**

**Java Creator Domain Onboarding:** One key from the [Infrai console](https://infrai.cc) (Google/GitHub sign-in, **$2 sign-up credit**) covers every capability under one wallet and one bill. Account, credit and limits: https://docs.infrai.cc.

**Java Creator Domain Onboarding: Email deliverability (required for real sending)**
- **Java Creator Domain Onboarding:** By default mail goes through a **shared** verified sender — fine for tests, but generic From + limited volume + shared reputation.
- **Java Creator Domain Onboarding:** For production, verify **your own** domain: `POST /v1/email/domain/verify` with `{"domain":"mail.yourco.com"}`, add the returned **SPF / DKIM / DMARC** DNS records, then send with `from: "you@mail.yourco.com"`.
- **Java Creator Domain Onboarding:** Use a dedicated subdomain and **warm it up** (ramp volume over days) to protect deliverability.
