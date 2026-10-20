package vn.edu.uit.loyalty.domain;

import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class LedgerTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + 2 * Short.MAX_VALUE);

    public static Ledger getLedgerSample1() {
        return new Ledger().id(1L).pointsDelta(1);
    }

    public static Ledger getLedgerSample2() {
        return new Ledger().id(2L).pointsDelta(2);
    }

    public static Ledger getLedgerRandomSampleGenerator() {
        return new Ledger().id(longCount.incrementAndGet()).pointsDelta(intCount.incrementAndGet());
    }
}
