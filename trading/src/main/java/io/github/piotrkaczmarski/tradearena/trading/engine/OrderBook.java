package io.github.piotrkaczmarski.tradearena.trading.engine;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;

public class OrderBook {

    private final TreeMap<BigDecimal, Deque<Bid>> bids = new TreeMap<>(Comparator.reverseOrder());
    private final TreeMap<BigDecimal, Deque<Ask>> asks = new TreeMap<>();

    public List<Trade> addBid(Bid bid) {
        Optional<Ask> bestAsk = findBestAsk();

        List<Trade> trades = new ArrayList<>();
        Bid currentBid = bid;

        while (bestAsk.isPresent()) {
            Ask ask = bestAsk.get();

            // Ask too high for the bid
            if (currentBid.price().compareTo(ask.price()) < 0) {
                break;
            }

            asks.firstEntry().getValue().remove(ask);
            if (asks.firstEntry().getValue().isEmpty()) {
                asks.remove(ask.price());
            }

            if (ask.quantity() >= currentBid.quantity()) {
                // current bid fully satisfied
                int quantity = currentBid.quantity();
                trades.add(new Trade(ask.player(), currentBid.player(), ask.price(), quantity));

                int leftoverAskQuantity = ask.quantity() - currentBid.quantity();
                if (leftoverAskQuantity > 0) {
                    Ask shrunkAsk = new Ask(ask.player(), ask.price(), leftoverAskQuantity);

                    asks.computeIfAbsent(shrunkAsk.price(), _ -> new ArrayDeque<>());
                    asks.get(shrunkAsk.price()).addFirst(shrunkAsk);
                }

                currentBid = null;
                break;
            } else {
                // partial trade for the bid, trade happens with the asks quantity and price, because the whole ask was filled
                int tradeQuantity = ask.quantity();
                trades.add(new Trade(ask.player(), currentBid.player(), ask.price(), tradeQuantity));

                // Leftover bid
                int leftoverQuantity = currentBid.quantity() - ask.quantity();
                currentBid = new Bid(
                    currentBid.player(), currentBid.price(), leftoverQuantity
                );
                bestAsk = findBestAsk();
            }
        }

        if (currentBid != null) {
            bids.computeIfAbsent(currentBid.price(), (_ -> new ArrayDeque<>())).add(currentBid);
        }

        return trades;
    }

    public Optional<Bid> findBestBid() {
        return Optional.ofNullable(bids.firstEntry()) // First entry - highest price, reversed order!
            .map(level -> level.getValue().peek());
    }

    public List<Trade> addAsk(Ask ask) {
        asks.computeIfAbsent(ask.price(), (_ -> new ArrayDeque<>()))
            .add(ask);

        return Collections.emptyList(); // Testing
    }

    public Optional<Ask> findBestAsk() {
        return Optional.ofNullable(asks.firstEntry()) // First entry - lowest price
            .map(level -> level.getValue().peek());
    }
}
