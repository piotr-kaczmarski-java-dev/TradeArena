package io.github.piotrkaczmarski.tradearena.trading.engine;

import java.math.BigDecimal;
import java.util.Objects;

public record Ask(String player, BigDecimal price, int quantity) {
    public Ask {
        Objects.requireNonNull(player, "player must not be null");
        if (player.isBlank()) {
            throw new IllegalArgumentException("player cannot be blank");
        }
        Objects.requireNonNull(price, "price must not be null");
        if (price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("price must be positive");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
    }
}
