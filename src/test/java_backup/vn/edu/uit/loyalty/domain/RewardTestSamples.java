package vn.edu.uit.loyalty.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class RewardTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + 2 * Short.MAX_VALUE);

    public static Reward getRewardSample1() {
        return new Reward().id(1L).name("name1").description("description1").pointsRequired(1).stockQuantity(1).validityDays(1).version(1L);
    }

    public static Reward getRewardSample2() {
        return new Reward().id(2L).name("name2").description("description2").pointsRequired(2).stockQuantity(2).validityDays(2).version(2L);
    }

    public static Reward getRewardRandomSampleGenerator() {
        return new Reward()
            .id(longCount.incrementAndGet())
            .name(UUID.randomUUID().toString())
            .description(UUID.randomUUID().toString())
            .pointsRequired(intCount.incrementAndGet())
            .stockQuantity(intCount.incrementAndGet())
            .validityDays(intCount.incrementAndGet())
            .version(longCount.incrementAndGet());
    }
}
