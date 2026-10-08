package vn.edu.uit.loyalty.domain;

import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class WalletTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + 2 * Short.MAX_VALUE);

    public static Wallet getWalletSample1() {
        return new Wallet().id(1L).balanceCache(1).version(1L);
    }

    public static Wallet getWalletSample2() {
        return new Wallet().id(2L).balanceCache(2).version(2L);
    }

    public static Wallet getWalletRandomSampleGenerator() {
        return new Wallet().id(longCount.incrementAndGet()).balanceCache(intCount.incrementAndGet()).version(longCount.incrementAndGet());
    }
}
