package io.github.piotrkaczmarski.tradearena.trading.engine;

import java.math.BigDecimal;
import java.util.Objects;

public record Trade(String sellerId, String buyerId, BigDecimal price, int quantity) {

    public Trade {
        Objects.requireNonNull(sellerId, "sellerId must not be null");
        if (sellerId.isBlank()) {
            throw new IllegalArgumentException("sellerId cannot be blank");
        }
        Objects.requireNonNull(buyerId, "buyerId must not be null");
        if (buyerId.isBlank()) {
            throw new IllegalArgumentException("buyerId cannot be blank");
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
