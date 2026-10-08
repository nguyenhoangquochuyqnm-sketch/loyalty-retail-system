package vn.edu.uit.loyalty.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public class UserAccountTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    public static UserAccount getUserAccountSample1() {
        return new UserAccount().id(1L).email("email1").passwordHash("passwordHash1").name("name1");
    }

    public static UserAccount getUserAccountSample2() {
        return new UserAccount().id(2L).email("email2").passwordHash("passwordHash2").name("name2");
    }

    public static UserAccount getUserAccountRandomSampleGenerator() {
        return new UserAccount()
            .id(longCount.incrementAndGet())
            .email(UUID.randomUUID().toString())
            .passwordHash(UUID.randomUUID().toString())
            .name(UUID.randomUUID().toString());
    }
}
