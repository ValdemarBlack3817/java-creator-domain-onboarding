package com.example.creatorcommerce.infrai;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class InfraiClient {
    private static final String BASE_URL = "https://api.infrai.cc";
    private final HttpClient http = HttpClient.newHttpClient();
    private final String key;

    public InfraiClient() {
        this.key = requireKey();
    }

    public String request(String method, String path, String json) throws IOException, InterruptedException {
        for (int attempt = 0; attempt < 3; attempt++) {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + path))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + key)
                    .header("Content-Type", "application/json")
                    .header("Idempotency-Key", "creator-domain-" + Integer.toHexString((method + path + json).hashCode()));
            HttpRequest.BodyPublisher body = json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json);
            HttpRequest request = builder.method(method, body).build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            if (envelope.contains("\"ok\":false")) {
                throw new IOException("Infrai request rejected: " + errorCode(envelope));
            }
            if (response.statusCode() == 429 && attempt < 2) {
                Thread.sleep((long) Math.pow(2, attempt) * 500L);
                continue;
            }
            if (response.statusCode() >= 500) {
                throw new IOException("Infrai transport response: " + response.statusCode());
            }
            return envelope;
        }
        throw new IOException("Infrai request retry budget exhausted");
    }

    public String emailDomainVerify(String domain) throws IOException, InterruptedException {
        return request("POST", "/v1/email/domain/verify", json("domain", domain));
    }

    public String dnsDomainVerify(String domain) throws IOException, InterruptedException {
        return request("POST", "/v1/dns/domain/verify", json("domain", domain));
    }

    public String dnsRecordUpsert(String zoneId, String type, String name, String content) throws IOException, InterruptedException {
        return request("PUT", "/v1/dns/record/upsert", "{\"zone_id\":\"" + esc(zoneId) + "\",\"record_type\":\"" + esc(type) + "\",\"name\":\"" + esc(name) + "\",\"content\":\"" + esc(content) + "\"}");
    }

    public String emailSend(String to, String subject, String body) throws IOException, InterruptedException {
        // The application call is the same pattern as infrai.email.send.
        return request("POST", "/v1/email/send", "{\"to\":\"" + esc(to) + "\",\"subject\":\"" + esc(subject) + "\",\"body\":\"" + esc(body) + "\"}");
    }

    public static String value(String json, String field) {
        Matcher matcher = Pattern.compile("\\\"" + Pattern.quote(field) + "\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"").matcher(json);
        return matcher.find() ? matcher.group(1) : "";
    }

    public static String verificationStatus(String json) {
        Matcher matcher = Pattern.compile("\\\"verification\\\"\\s*:\\s*\\{[^}]*\\\"status\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"").matcher(json);
        return matcher.find() ? matcher.group(1) : value(json, "status");
    }

    private static String requireKey() {
        String value = System.getenv("INFRAI_API_KEY");
        if (value == null || value.isBlank()) throw new IllegalStateException("INFRAI_API_KEY is required");
        return value;
    }

    private static String json(String name, String value) { return "{\"" + name + "\":\"" + esc(value) + "\"}"; }
    private static String esc(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\""); }
    private static String errorCode(String json) { String code = value(json, "code"); return code.isBlank() ? "request error" : code; }
}
