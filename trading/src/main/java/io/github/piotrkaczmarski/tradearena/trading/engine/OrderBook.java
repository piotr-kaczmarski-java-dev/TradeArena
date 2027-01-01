package io.github.piotrkaczmarski.tradearena.trading.engine;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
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
        Optional<Bid> bestBid = findBestBid();

        List<Trade> trades = new ArrayList<>();
        Ask currentAsk = ask;

        while (bestBid.isPresent()) {
            Bid bid = bestBid.get();

            // Ask too high for the bid
            if (currentAsk.price().compareTo(bid.price()) > 0) {
                break;
            }

            bids.firstEntry().getValue().remove(bid);
            if (bids.firstEntry().getValue().isEmpty()) {
                bids.remove(bid.price());
            }

            if (bid.quantity() >= currentAsk.quantity()) {
                // current ask fully satisfied
                int quantity = currentAsk.quantity();
                trades.add(new Trade(currentAsk.player(), bid.player(), bid.price(), quantity));

                int leftoverBidQuantity = bid.quantity() - currentAsk.quantity();
                if (leftoverBidQuantity > 0) {
                    Bid shrunkBid = new Bid(bid.player(), bid.price(), leftoverBidQuantity);

                    bids.computeIfAbsent(shrunkBid.price(), _ -> new ArrayDeque<>());
                    bids.get(shrunkBid.price()).addFirst(shrunkBid);
                }

                currentAsk = null;
                break;
            } else {
                // partial trade for the ask, trade happens with the bids quantity and price, because the whole bid was filled
                int tradeQuantity = bid.quantity();
                trades.add(new Trade(currentAsk.player(), bid.player(), bid.price(), tradeQuantity));

                // Leftover ask
                int leftoverQuantity = currentAsk.quantity() - bid.quantity();
                currentAsk = new Ask(
                    currentAsk.player(), currentAsk.price(), leftoverQuantity
                );
                bestBid = findBestBid();
            }
        }

        if (currentAsk != null) {
            asks.computeIfAbsent(currentAsk.price(), (_ -> new ArrayDeque<>())).add(currentAsk);
        }

        return trades;
    }

    public Optional<Ask> findBestAsk() {
        return Optional.ofNullable(asks.firstEntry()) // First entry - lowest price
            .map(level -> level.getValue().peek());
    }
}
