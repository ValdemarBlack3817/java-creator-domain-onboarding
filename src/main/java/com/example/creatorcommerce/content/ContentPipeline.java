package com.example.creatorcommerce.content;

public final class ContentPipeline {
    public ProcessedAsset process(DigitalAsset asset) {
        if (asset.bytes() <= 0) throw new IllegalArgumentException("asset must contain bytes");
        return new ProcessedAsset(asset.id(), asset.title(), "ready");
    }

    public SubscriberUpdate update(ProcessedAsset asset, String subscriberEmail) {
        return new SubscriberUpdate(subscriberEmail, "New asset: " + asset.title(), asset.state());
    }

    public record DigitalAsset(String id, String title, long bytes) {}
    public record ProcessedAsset(String id, String title, String state) {}
    public record SubscriberUpdate(String email, String subject, String assetState) {}
}
