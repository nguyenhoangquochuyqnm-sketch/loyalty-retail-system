package vn.edu.uit.loyalty.domain;

import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class LedgerAllocationTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + 2 * Short.MAX_VALUE);

    public static LedgerAllocation getLedgerAllocationSample1() {
        return new LedgerAllocation().id(1L).points(1);
    }

    public static LedgerAllocation getLedgerAllocationSample2() {
        return new LedgerAllocation().id(2L).points(2);
    }

    public static LedgerAllocation getLedgerAllocationRandomSampleGenerator() {
        return new LedgerAllocation().id(longCount.incrementAndGet()).points(intCount.incrementAndGet());
    }
}
