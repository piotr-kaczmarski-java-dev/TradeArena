package io.github.piotrkaczmarski.tradearena.trading.engine;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Optional;
import java.util.Queue;
import java.util.TreeMap;

public class OrderBook {

    private final TreeMap<BigDecimal, Queue<Bid>> bids = new TreeMap<>(Comparator.reverseOrder());
    private final TreeMap<BigDecimal, Queue<Ask>> asks = new TreeMap<>();

    public void addBid(Bid bid) {
        bids.computeIfAbsent(bid.price(), (_ -> new ArrayDeque<>()))
            .add(bid);
    }

    public Optional<Bid> findBestBid() {
        return Optional.ofNullable(bids.firstEntry()) // First entry - highest price, reversed order!
            .map(level ->level.getValue().peek());
    }

    public void addAsk(Ask ask) {
        asks.computeIfAbsent(ask.price(), (_ -> new ArrayDeque<>()))
            .add(ask);
    }

    public Optional<Ask> findBestAsk() {
        return Optional.ofNullable(asks.firstEntry()) // First entry - lowest price
            .map(level ->level.getValue().peek());
    }
}
