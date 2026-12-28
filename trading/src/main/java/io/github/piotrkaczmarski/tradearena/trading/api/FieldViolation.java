package io.github.piotrkaczmarski.tradearena.trading.api;

public record FieldViolation(
    String field,
    String message
) {
}
