package vn.edu.uit.loyalty.domain;

import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;

public class TierHistoryTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    public static TierHistory getTierHistorySample1() {
        return new TierHistory().id(1L);
    }

    public static TierHistory getTierHistorySample2() {
        return new TierHistory().id(2L);
    }

    public static TierHistory getTierHistoryRandomSampleGenerator() {
        return new TierHistory().id(longCount.incrementAndGet());
    }
}
