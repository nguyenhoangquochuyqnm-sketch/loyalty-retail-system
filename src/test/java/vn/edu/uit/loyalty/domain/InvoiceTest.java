package vn.edu.uit.loyalty.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.uit.loyalty.domain.InvoiceTestSamples.*;
import static vn.edu.uit.loyalty.domain.MemberTestSamples.*;
import static vn.edu.uit.loyalty.domain.StoreTestSamples.*;
import static vn.edu.uit.loyalty.domain.UserAccountTestSamples.*;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class InvoiceTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Invoice.class);
        Invoice invoice1 = getInvoiceSample1();
        Invoice invoice2 = new Invoice();
        assertThat(invoice1).isNotEqualTo(invoice2);

        invoice2.setId(invoice1.getId());
        assertThat(invoice1).isEqualTo(invoice2);

        invoice2 = getInvoiceSample2();
        assertThat(invoice1).isNotEqualTo(invoice2);
    }

    @Test
    void memberTest() {
        Invoice invoice = getInvoiceRandomSampleGenerator();
        Member memberBack = getMemberRandomSampleGenerator();

        invoice.setMember(memberBack);
        assertThat(invoice.getMember()).isEqualTo(memberBack);

        invoice.member(null);
        assertThat(invoice.getMember()).isNull();
    }

    @Test
    void storeTest() {
        Invoice invoice = getInvoiceRandomSampleGenerator();
        Store storeBack = getStoreRandomSampleGenerator();

        invoice.setStore(storeBack);
        assertThat(invoice.getStore()).isEqualTo(storeBack);

        invoice.store(null);
        assertThat(invoice.getStore()).isNull();
    }

    @Test
    void cashierTest() {
        Invoice invoice = getInvoiceRandomSampleGenerator();
        UserAccount userAccountBack = getUserAccountRandomSampleGenerator();

        invoice.setCashier(userAccountBack);
        assertThat(invoice.getCashier()).isEqualTo(userAccountBack);

        invoice.cashier(null);
        assertThat(invoice.getCashier()).isNull();
    }
}
