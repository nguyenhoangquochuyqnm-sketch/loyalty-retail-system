package vn.edu.uit.loyalty.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public class SystemConfigTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    public static SystemConfig getSystemConfigSample1() {
        return new SystemConfig().id(1L).configKey("configKey1").configValue("configValue1");
    }

    public static SystemConfig getSystemConfigSample2() {
        return new SystemConfig().id(2L).configKey("configKey2").configValue("configValue2");
    }

    public static SystemConfig getSystemConfigRandomSampleGenerator() {
        return new SystemConfig()
            .id(longCount.incrementAndGet())
            .configKey(UUID.randomUUID().toString())
            .configValue(UUID.randomUUID().toString());
    }
}
