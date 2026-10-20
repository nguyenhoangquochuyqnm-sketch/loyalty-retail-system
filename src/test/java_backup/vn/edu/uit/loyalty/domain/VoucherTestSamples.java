package vn.edu.uit.loyalty.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public class VoucherTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    public static Voucher getVoucherSample1() {
        return new Voucher().id(1L).code(UUID.fromString("23d8dc04-a48b-45d9-a01d-4b728f0ad4aa")).idempotencyKey("idempotencyKey1");
    }

    public static Voucher getVoucherSample2() {
        return new Voucher().id(2L).code(UUID.fromString("ad79f240-3727-46c3-b89f-2cf6ebd74367")).idempotencyKey("idempotencyKey2");
    }

    public static Voucher getVoucherRandomSampleGenerator() {
        return new Voucher().id(longCount.incrementAndGet()).code(UUID.randomUUID()).idempotencyKey(UUID.randomUUID().toString());
    }
}
