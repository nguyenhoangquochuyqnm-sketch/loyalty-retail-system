package vn.edu.uit.loyalty.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public class IdempotencyKeyTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    public static IdempotencyKey getIdempotencyKeySample1() {
        return new IdempotencyKey().id(1L).idKey("idKey1");
    }

    public static IdempotencyKey getIdempotencyKeySample2() {
        return new IdempotencyKey().id(2L).idKey("idKey2");
    }

    public static IdempotencyKey getIdempotencyKeyRandomSampleGenerator() {
        return new IdempotencyKey().id(longCount.incrementAndGet()).idKey(UUID.randomUUID().toString());
    }
}
