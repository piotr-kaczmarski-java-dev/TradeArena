package io.github.piotrkaczmarski.tradearena.trading.api;

public record OrderResponse(
    String id,
    Status status
) {
    public enum Status {
        ACCEPTED
    }
}
