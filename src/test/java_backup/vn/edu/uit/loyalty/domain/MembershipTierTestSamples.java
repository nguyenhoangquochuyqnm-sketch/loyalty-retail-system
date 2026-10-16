package vn.edu.uit.loyalty.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class MembershipTierTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + 2 * Short.MAX_VALUE);

    public static MembershipTier getMembershipTierSample1() {
        return new MembershipTier().id(1L).name("name1").rankOrder(1).evaluationMonths(1).benefits("benefits1").version(1L);
    }

    public static MembershipTier getMembershipTierSample2() {
        return new MembershipTier().id(2L).name("name2").rankOrder(2).evaluationMonths(2).benefits("benefits2").version(2L);
    }

    public static MembershipTier getMembershipTierRandomSampleGenerator() {
        return new MembershipTier()
            .id(longCount.incrementAndGet())
            .name(UUID.randomUUID().toString())
            .rankOrder(intCount.incrementAndGet())
            .evaluationMonths(intCount.incrementAndGet())
            .benefits(UUID.randomUUID().toString())
            .version(longCount.incrementAndGet());
    }
}
