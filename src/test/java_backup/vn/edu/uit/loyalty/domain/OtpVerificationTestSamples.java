package vn.edu.uit.loyalty.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class OtpVerificationTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);
    private static final AtomicInteger intCount = new AtomicInteger(random.nextInt() + 2 * Short.MAX_VALUE);

    public static OtpVerification getOtpVerificationSample1() {
        return new OtpVerification().id(1L).email("email1").name("name1").passwordHash("passwordHash1").otpHash("otpHash1").attempts(1);
    }

    public static OtpVerification getOtpVerificationSample2() {
        return new OtpVerification().id(2L).email("email2").name("name2").passwordHash("passwordHash2").otpHash("otpHash2").attempts(2);
    }

    public static OtpVerification getOtpVerificationRandomSampleGenerator() {
        return new OtpVerification()
            .id(longCount.incrementAndGet())
            .email(UUID.randomUUID().toString())
            .name(UUID.randomUUID().toString())
            .passwordHash(UUID.randomUUID().toString())
            .otpHash(UUID.randomUUID().toString())
            .attempts(intCount.incrementAndGet());
    }
}
