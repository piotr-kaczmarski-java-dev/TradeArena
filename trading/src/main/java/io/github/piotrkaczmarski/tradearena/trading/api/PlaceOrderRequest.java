package io.github.piotrkaczmarski.tradearena.trading.api;

import io.github.piotrkaczmarski.tradearena.trading.engine.Side;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record PlaceOrderRequest(
    @NotBlank String player,
    @NotBlank String instrument,
    @NotNull Side side,
    @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal price,
    @NotNull @Positive Integer quantity
) {
    public PlaceOrderRequest {
        instrument = instrument == null ? null : instrument.strip();
    }
}
