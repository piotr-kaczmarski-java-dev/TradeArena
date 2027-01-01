package io.github.piotrkaczmarski.tradearena.trading.engine;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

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

    @Test
    void returnsTradeWhenAskMatchesIncomingBid() {
        OrderBook orderBook = new OrderBook();

        Ask ask = new Ask(
            "player-id-1",
            new BigDecimal("100.00"),
            10
        );
        List<Trade> askTrades = orderBook.addAsk(ask);

        Bid bid = new Bid(
            "player-id-2",
            new BigDecimal("102.00"),
            4
        );

        List<Trade> bidTrades = orderBook.addBid(bid);

        Trade expectedTrade = new Trade(
            ask.player(),
            bid.player(),
            ask.price(),
            bid.quantity()
        );

        assertThat(askTrades).isEmpty();
        assertThat(bidTrades).containsExactly(expectedTrade);

        Ask expectedBest = new Ask(
            "player-id-1",
            new BigDecimal("100.00"),
            6
        );
        Optional<Ask> bestAsk = orderBook.findBestAsk();
        assertThat(bestAsk).contains(expectedBest);

        Optional<Bid> bestBid = orderBook.findBestBid();
        assertThat(bestBid).isEmpty();
    }

    @Test
    void returnsNoTradeWhenAskTooHighForANewBid() {
        OrderBook orderBook = new OrderBook();

        Ask ask = new Ask(
            "player-id-1",
            new BigDecimal("100.01"),
            10
        );
        List<Trade> askTrades = orderBook.addAsk(ask);

        Bid bid = new Bid(
            "player-id-2",
            new BigDecimal("100.00"),
            4
        );
        List<Trade> bidTrades = orderBook.addBid(bid);

        assertThat(askTrades).isEmpty();
        assertThat(bidTrades).isEmpty();

        Optional<Ask> bestAsk = orderBook.findBestAsk();
        assertThat(bestAsk).contains(ask);

        Optional<Bid> bestBid = orderBook.findBestBid();
        assertThat(bestBid).contains(bid);
    }


    @Test
    void asksKeepTheInsertionOrderWhenPartialAsksAreCreated() {
        OrderBook orderBook = new OrderBook();

        Ask annasAsk = new Ask(
            "player-id-anna",
            new BigDecimal("100.00"),
            10
        );
        List<Trade> askTrades = orderBook.addAsk(annasAsk);
        assertThat(askTrades).isEmpty();

        Ask carlsAsk = new Ask(
            "player-id-carl",
            new BigDecimal("100.00"),
            5
        );
        askTrades = orderBook.addAsk(carlsAsk);
        assertThat(askTrades).isEmpty();

        Bid bobsBid = new Bid(
            "player-id-bob",
            new BigDecimal("100.00"),
            4
        );
        List<Trade> bobsTrades = orderBook.addBid(bobsBid);
        Trade expectedBobsTrade = new Trade(
            annasAsk.player(),
            bobsBid.player(),
            annasAsk.price(),
            bobsBid.quantity()
        );
        assertThat(bobsTrades)
            .containsExactly(expectedBobsTrade);

        Bid davesBid = new Bid(
            "player-id-dave",
            new BigDecimal("100.00"),
            3
        );
        List<Trade> davesTrades = orderBook.addBid(davesBid);
        Trade expectedDavesTrade = new Trade(
            annasAsk.player(),
            davesBid.player(),
            annasAsk.price(),
            davesBid.quantity()
        );
        assertThat(davesTrades)
            .containsExactly(expectedDavesTrade);

        Optional<Ask> bestAsk = orderBook.findBestAsk();

        assertThat(bestAsk)
            .get()
            .extracting(Ask::player, Ask::quantity)
            .containsExactly(annasAsk.player(), 3);
    }

    @Test
    void askRemovedWhenExactlySatisfiedByIncomingBid() {
        OrderBook orderBook = new OrderBook();

        Ask annasAsk = new Ask(
            "player-id-anna",
            new BigDecimal("100.00"),
            10
        );
        List<Trade> askTrades = orderBook.addAsk(annasAsk);
        assertThat(askTrades).isEmpty();

        Bid bobsBid = new Bid(
            "player-id-bob",
            new BigDecimal("100.00"),
            10
        );
        List<Trade> bobsTrades = orderBook.addBid(bobsBid);
        Trade expectedBobsTrade = new Trade(
            annasAsk.player(),
            bobsBid.player(),
            annasAsk.price(),
            bobsBid.quantity()
        );
        assertThat(bobsTrades)
            .containsExactly(expectedBobsTrade);

        Optional<Ask> bestAsk = orderBook.findBestAsk();
        assertThat(bestAsk).isEmpty();

        Optional<Bid> bestBid = orderBook.findBestBid();
        assertThat(bestBid).isEmpty();
    }

    @Test
    void bestAskPriceChangesWhenAllTheAsksForThePriceAreFilled() {
        OrderBook orderBook = new OrderBook();

        Ask annasAsk = new Ask(
            "player-id-anna",
            new BigDecimal("100.00"),
            10
        );
        List<Trade> askTrades = orderBook.addAsk(annasAsk);
        assertThat(askTrades).isEmpty();

        Ask carlsAsk = new Ask(
            "player-id-carl",
            new BigDecimal("101.00"),
            5
        );
        askTrades = orderBook.addAsk(carlsAsk);
        assertThat(askTrades).isEmpty();

        Bid bobsBid = new Bid(
            "player-id-bob",
            new BigDecimal("100.00"),
            10
        );
        List<Trade> bobsTrades = orderBook.addBid(bobsBid);
        Trade expectedBobsTrade = new Trade(
            annasAsk.player(),
            bobsBid.player(),
            annasAsk.price(),
            bobsBid.quantity()
        );
        assertThat(bobsTrades)
            .containsExactly(expectedBobsTrade);

        Optional<Ask> bestAsk = orderBook.findBestAsk();
        assertThat(bestAsk).contains(carlsAsk);

        Bid davesBid = new Bid(
            "player-id-dave",
            new BigDecimal("101.00"),
            5
        );
        List<Trade> davesTrades = orderBook.addBid(davesBid);
        Trade expectedDavesTrade = new Trade(
            carlsAsk.player(),
            davesBid.player(),
            carlsAsk.price(),
            davesBid.quantity()
        );
        assertThat(davesTrades)
            .containsExactly(expectedDavesTrade);

        bestAsk = orderBook.findBestAsk();
        assertThat(bestAsk).isEmpty();
        Optional<Bid> bestBid = orderBook.findBestBid();
        assertThat(bestBid).isEmpty();
    }

    @Test
    void tradesTheQuantityThatWasSetOnTheIncomingMatchedBid() {
        //Bob's bid of 10 against Anna's 4 and Carl's 6
        OrderBook orderBook = new OrderBook();

        Ask annasAsk = new Ask(
            "player-id-anna",
            new BigDecimal("100.00"),
            4
        );
        List<Trade> askTrades = orderBook.addAsk(annasAsk);
        assertThat(askTrades).isEmpty();

        Ask carlsAsk = new Ask(
            "player-id-carl",
            new BigDecimal("101.00"),
            6
        );
        askTrades = orderBook.addAsk(carlsAsk);
        assertThat(askTrades).isEmpty();

        Bid bobsBid = new Bid(
            "player-id-bob",
            new BigDecimal("102.00"),
            10
        );
        List<Trade> bobsTrades = orderBook.addBid(bobsBid);
        List<Trade> expectedBobsTrades = List.of(
            new Trade(
                annasAsk.player(),
                bobsBid.player(),
                annasAsk.price(),
                annasAsk.quantity()
            ),
            new Trade(
                carlsAsk.player(),
                bobsBid.player(),
                carlsAsk.price(),
                carlsAsk.quantity()
            )
        );
        assertThat(bobsTrades)
            .containsExactlyElementsOf(expectedBobsTrades);

        Optional<Ask> bestAsk = orderBook.findBestAsk();
        assertThat(bestAsk).isEmpty();
        Optional<Bid> bestBid = orderBook.findBestBid();
        assertThat(bestBid).isEmpty();
    }

    @Test
    void savesUnfulfilledPortionOfABidAsANewBid() {
        OrderBook orderBook = new OrderBook();

        Ask annasAsk = new Ask(
            "player-id-anna",
            new BigDecimal("100.00"),
            4
        );
        List<Trade> askTrades = orderBook.addAsk(annasAsk);
        assertThat(askTrades).isEmpty();

        Bid bobsBid = new Bid(
            "player-id-bob",
            new BigDecimal("102.00"),
            10
        );
        List<Trade> bobsTrades = orderBook.addBid(bobsBid);
        Trade expectedBobsTrade = new Trade(
            annasAsk.player(),
            bobsBid.player(),
            annasAsk.price(),
            annasAsk.quantity()
        );
        assertThat(bobsTrades)
            .containsExactly(expectedBobsTrade);

        Optional<Ask> bestAsk = orderBook.findBestAsk();
        assertThat(bestAsk).isEmpty();

        Bid expectedBestBid = new Bid(
            bobsBid.player(),
            bobsBid.price(),
            6
        );
        Optional<Bid> bestBid = orderBook.findBestBid();
        assertThat(bestBid).contains(expectedBestBid);
    }

    @Test
    void returnsTradeWhenBidMatchesIncomingAsk() {
        OrderBook orderBook = new OrderBook();

        Bid bid = new Bid(
            "player-id-2",
            new BigDecimal("102.00"),
            10
        );

        List<Trade> bidTrades = orderBook.addBid(bid);
        assertThat(bidTrades).isEmpty();

        Ask ask = new Ask(
            "player-id-1",
            new BigDecimal("101.00"),
            10
        );
        List<Trade> askTrades = orderBook.addAsk(ask);

        Trade expectedTrade = new Trade(
            ask.player(),
            bid.player(),
            bid.price(),
            bid.quantity()
        );
        assertThat(askTrades).containsExactly(expectedTrade);

        Optional<Ask> bestAsk = orderBook.findBestAsk();
        assertThat(bestAsk).isEmpty();

        Optional<Bid> bestBid = orderBook.findBestBid();
        assertThat(bestBid).isEmpty();
    }

    @Test
    void tradesTheQuantityThatWasSetOnTheIncomingMatchedAsk() {
        OrderBook orderBook = new OrderBook();

        Bid bobsBid = new Bid(
            "test-bob",
            new BigDecimal("102.00"),
            4
        );
        List<Trade> bobsTrades = orderBook.addBid(bobsBid);
        assertThat(bobsTrades).isEmpty();

        Bid davidsBid = new Bid(
            "test-david",
            new BigDecimal("101.00"),
            3
        );
        List<Trade> davidsTrades = orderBook.addBid(davidsBid);
        assertThat(davidsTrades).isEmpty();

        Ask annasAsk = new Ask(
            "test-anna",
            new BigDecimal("100.00"),
            10
        );
        List<Trade> annasTrades = orderBook.addAsk(annasAsk);

        List<Trade> expectedAnnasTrades = List.of(
            new Trade(
                annasAsk.player(),
                bobsBid.player(),
                new BigDecimal("102.00"),
                4
            ),
            new Trade(
                annasAsk.player(),
                davidsBid.player(),
                new BigDecimal("101.00"),
                3
            )
        );

        assertThat(annasTrades)
            .containsExactlyElementsOf(expectedAnnasTrades);


        Optional<Ask> bestAsk = orderBook.findBestAsk();
        Ask expectedBestAsk = new Ask(
            "test-anna",
            new BigDecimal("100.00"),
            3
        );
        assertThat(bestAsk).contains(expectedBestAsk);

        Optional<Bid> bestBid = orderBook.findBestBid();
        assertThat(bestBid).isEmpty();
    }
}
