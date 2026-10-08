package vn.edu.uit.loyalty.domain;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public class InvoiceTestSamples {

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    public static Invoice getInvoiceSample1() {
        return new Invoice().id(1L).invoiceNo("invoiceNo1");
    }

    public static Invoice getInvoiceSample2() {
        return new Invoice().id(2L).invoiceNo("invoiceNo2");
    }

    public static Invoice getInvoiceRandomSampleGenerator() {
        return new Invoice().id(longCount.incrementAndGet()).invoiceNo(UUID.randomUUID().toString());
    }
}
