package io.github.piotrkaczmarski.tradearena.trading.engine;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import java.util.Optional;

class OrderBookTest {

    @Test
    void returnsNoBidWhenBookHasNoBestBid() {
        OrderBook orderBook = new OrderBook();

        Optional<Bid> bestBid = orderBook.findBestBid();

        assertThat(bestBid).isEmpty();
    }

    @Test
    void returnsBestBidWhenThereIsOne() {
        OrderBook orderBook = new OrderBook();

        // Best bid has the highest price
        Bid expectedBestBid = new Bid(
            "player-id",
            new BigDecimal("100"),
            1
        );

        orderBook.addBid(new Bid(
            "player-id-2",
            new BigDecimal("99"),
            1
        ));

        orderBook.addBid(expectedBestBid);

        Optional<Bid> bestBid = orderBook.findBestBid();

        assertThat(bestBid).contains(expectedBestBid);
    }

    @Test
    void returnsNoAskWhenBookHasNoBestAsk() {
        OrderBook orderBook = new OrderBook();

        Optional<Ask> bestAsk = orderBook.findBestAsk();

        assertThat(bestAsk).isEmpty();
    }

    @Test
    void returnsBestAskWhenThereIsOne() {
        OrderBook orderBook = new OrderBook();

        // Best ask has the lowest price
        Ask expectedBestAsk = new Ask(
            "player-id",
            new BigDecimal("99"),
            1
        );

        orderBook.addAsk(new Ask(
            "player-id-2",
            new BigDecimal("100"),
            1
        ));

        orderBook.addAsk(expectedBestAsk);

        Optional<Ask> bestAsk = orderBook.findBestAsk();

        assertThat(bestAsk).contains(expectedBestAsk);
    }

    @Test
    void returnsEarliestBidForTwoExactPrices() {
        OrderBook orderBook = new OrderBook();

        // Best bid is the one added first
        Bid expectedBestBid = new Bid(
            "player-id",
            new BigDecimal("100.00"),
            1
        );
        orderBook.addBid(expectedBestBid);

        orderBook.addBid(new Bid(
            "player-id-2",
            new BigDecimal("100"),
            1
        ));

        Optional<Bid> bestBid = orderBook.findBestBid();

        assertThat(bestBid).contains(expectedBestBid);
    }

    @Test
    void returnsEarliestAskForTwoExactPrices() {
        OrderBook orderBook = new OrderBook();

        // Best ask is the one added first
        Ask expectedBestAsk = new Ask(
            "player-id",
            new BigDecimal("100.00"),
            1
        );
        orderBook.addAsk(expectedBestAsk);

        orderBook.addAsk(new Ask(
            "player-id-2",
            new BigDecimal("100"),
            1
        ));

        Optional<Ask> bestAsk = orderBook.findBestAsk();

        assertThat(bestAsk).contains(expectedBestAsk);
    }
}
