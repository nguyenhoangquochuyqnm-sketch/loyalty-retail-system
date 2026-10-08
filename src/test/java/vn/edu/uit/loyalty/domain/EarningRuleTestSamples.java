package vn.edu.uit.loyalty.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public class EarningRuleTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    public static EarningRule getEarningRuleSample1() {
        return new EarningRule().id(1L).name("name1").version(1L);
    }

    public static EarningRule getEarningRuleSample2() {
        return new EarningRule().id(2L).name("name2").version(2L);
    }

    public static EarningRule getEarningRuleRandomSampleGenerator() {
        return new EarningRule().id(longCount.incrementAndGet()).name(UUID.randomUUID().toString()).version(longCount.incrementAndGet());
    }
}
