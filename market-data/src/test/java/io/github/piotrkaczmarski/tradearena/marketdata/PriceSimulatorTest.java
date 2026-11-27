package io.github.piotrkaczmarski.tradearena.marketdata;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PriceSimulatorTest {

    private static final double PRICE = 100.0d;
    private static final double SIGMA_PER_SQRT_HOUR = 0.1225d;
    private static final double DRIFT_CANCELLING_ITO_CORRECTION = (SIGMA_PER_SQRT_HOUR * SIGMA_PER_SQRT_HOUR) / 2d;
    private static final double SECONDS_PER_HOUR = 3_600d;
    private static final double ONE_SECOND = 1d / SECONDS_PER_HOUR; // in hours

    private final PriceSimulator ps = new PriceSimulator();

    // --- argument validation ---

    @ParameterizedTest(name = "price = {0}")
    @ValueSource(doubles = { Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 0.0d, -1.0d })
    void rejectsInvalidPrice(double price) {
        assertThatThrownBy(
                () -> ps.nextPrice(price, SIGMA_PER_SQRT_HOUR, ONE_SECOND, 0.5d, DRIFT_CANCELLING_ITO_CORRECTION, 0.0d))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("price");
    }

    @ParameterizedTest(name = "sigma = {0}")
    @ValueSource(doubles = { Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -0.1225d })
    void rejectsInvalidSigma(double sigma) {
        assertThatThrownBy(() -> ps.nextPrice(PRICE, sigma, ONE_SECOND, 0.5d, DRIFT_CANCELLING_ITO_CORRECTION, 0.0d))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sigma");
    }

    @ParameterizedTest(name = "z = {0}")
    @ValueSource(doubles = { Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY })
    void rejectsInvalidNormalDraw(double normalDraw) {
        assertThatThrownBy(
                () -> ps.nextPrice(
                        PRICE,
                        SIGMA_PER_SQRT_HOUR,
                        ONE_SECOND,
                        normalDraw,
                        DRIFT_CANCELLING_ITO_CORRECTION,
                        0.0d))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("normalDraw");
    }

    @ParameterizedTest(name = "dtHours = {0}")
    @ValueSource(doubles = { 0.0d, -1.0d, Double.NaN, Double.POSITIVE_INFINITY })
    void rejectsInvalidDtHours(double dtHours) {
        assertThatThrownBy(
                () -> ps.nextPrice(
                        PRICE,
                        SIGMA_PER_SQRT_HOUR,
                        dtHours,
                        0.5d,
                        DRIFT_CANCELLING_ITO_CORRECTION,
                        0.0d))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("dtHours");
    }

    // --- result range (valid inputs whose product overflows or underflows) ---

    @Test
    void throwsWhenStepOverflowsToInfinity() {
        assertThatThrownBy(() -> ps.nextPrice(PRICE, 1e6d, ONE_SECOND, 10.0d, DRIFT_CANCELLING_ITO_CORRECTION, 0.0d))
                .isInstanceOf(ArithmeticException.class);
    }

    @Test
    void throwsWhenStepUnderflowsToZero() {
        assertThatThrownBy(() -> ps.nextPrice(PRICE, 1e6d, ONE_SECOND, -10.0d, DRIFT_CANCELLING_ITO_CORRECTION, 0.0d))
                .isInstanceOf(ArithmeticException.class);
    }

    // --- behaviour with realistic sigma and a 1 s tick ---

    @Test
    void staysPositiveWhenNormalDrawIsVeryNegative() {
        double newPrice = ps
                .nextPrice(PRICE, SIGMA_PER_SQRT_HOUR, ONE_SECOND, -50.0d, DRIFT_CANCELLING_ITO_CORRECTION, 0.0d);

        assertThat(newPrice).isGreaterThan(0.0d);
    }

    @Test
    void returnsSamePriceWhenNormalDrawIsZero() {
        double newPrice = ps
                .nextPrice(PRICE, SIGMA_PER_SQRT_HOUR, ONE_SECOND, 0.0d, DRIFT_CANCELLING_ITO_CORRECTION, 0.0d);

        assertThat(newPrice).isEqualTo(PRICE); // exp(0) is exactly 1.0, so exact comparison is safe
    }

    @Test
    void risesWhenNormalDrawIsPositive() {
        double newPrice = ps
                .nextPrice(PRICE, SIGMA_PER_SQRT_HOUR, ONE_SECOND, 1.0d, DRIFT_CANCELLING_ITO_CORRECTION, 0.0d);

        assertThat(newPrice).isGreaterThan(PRICE);
    }

    @Test
    void fallsWhenNormalDrawIsNegative() {
        double newPrice = ps
                .nextPrice(PRICE, SIGMA_PER_SQRT_HOUR, ONE_SECOND, -1.0d, DRIFT_CANCELLING_ITO_CORRECTION, 0.0d);

        assertThat(newPrice).isLessThan(PRICE);
    }

    @Test
    void oneSecondStepIsAbout0_00204() {
        double logStep = logStep(ONE_SECOND, 1.0d);

        assertThat(logStep).isCloseTo(0.00204, within(0.00001d));
    }

    @Test
    void quadruplingDtHoursDoublesLogStep() {
        double oneSecond = logStep(ONE_SECOND, 1.0d);
        double fourSeconds = logStep(4 * ONE_SECOND, 1.0d);

        assertThat(fourSeconds / oneSecond).isCloseTo(2.0d, within(1e-9d)); // sqrt(4) = 2, not 4
    }

    @Test
    void subMillisecondDtHoursStillMovesPrice() {
        double newPrice = ps.nextPrice(
                PRICE,
                SIGMA_PER_SQRT_HOUR,
                0.0005d / SECONDS_PER_HOUR, // 0.5 ms
                1.0d,
                DRIFT_CANCELLING_ITO_CORRECTION,
                0.0d);

        assertThat(newPrice).isGreaterThan(PRICE);
    }

    @Test
    void driftAloneGrowsPriceAtRateMu() {
        double sigma = 0.0d;
        double driftPerHour = Math.log(2d);
        double dtHours = 1.0d;

        double next = ps.nextPrice(PRICE, sigma, dtHours, 1.0d, driftPerHour, 0.0d);

        assertThat(next).isCloseTo(PRICE * 2, within(1e-9d));
    }

    @Test
    void negativeDriftAloneShrinksPriceAtRateMu() {
        double sigma = 0.0d;
        double driftPerHour = -Math.log(2d);
        double dtHours = 1.0d;

        double next = ps.nextPrice(PRICE, sigma, dtHours, 1.0d, driftPerHour, 0.0d);

        assertThat(next).isCloseTo(PRICE * 1d / 2d, within(1e-9d));
    }

    private double logStep(double dtHours, double normalDraw) {
        return Math
                .log(
                        ps.nextPrice(
                                PRICE,
                                SIGMA_PER_SQRT_HOUR,
                                dtHours,
                                normalDraw,
                                DRIFT_CANCELLING_ITO_CORRECTION,
                                0.0d)
                                / PRICE);
    }

}
