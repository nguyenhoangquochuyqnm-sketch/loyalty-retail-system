package vn.edu.uit.loyalty.domain;

import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;

public class InvoiceRuleHitTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    public static InvoiceRuleHit getInvoiceRuleHitSample1() {
        return new InvoiceRuleHit().id(1L);
    }

    public static InvoiceRuleHit getInvoiceRuleHitSample2() {
        return new InvoiceRuleHit().id(2L);
    }

    public static InvoiceRuleHit getInvoiceRuleHitRandomSampleGenerator() {
        return new InvoiceRuleHit().id(longCount.incrementAndGet());
    }
}
