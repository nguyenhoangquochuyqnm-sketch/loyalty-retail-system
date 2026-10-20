package vn.edu.uit.loyalty.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.uit.loyalty.domain.EarningRuleTestSamples.*;
import static vn.edu.uit.loyalty.domain.InvoiceRuleHitTestSamples.*;
import static vn.edu.uit.loyalty.domain.InvoiceTestSamples.*;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class InvoiceRuleHitTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(InvoiceRuleHit.class);
        InvoiceRuleHit invoiceRuleHit1 = getInvoiceRuleHitSample1();
        InvoiceRuleHit invoiceRuleHit2 = new InvoiceRuleHit();
        assertThat(invoiceRuleHit1).isNotEqualTo(invoiceRuleHit2);

        invoiceRuleHit2.setId(invoiceRuleHit1.getId());
        assertThat(invoiceRuleHit1).isEqualTo(invoiceRuleHit2);

        invoiceRuleHit2 = getInvoiceRuleHitSample2();
        assertThat(invoiceRuleHit1).isNotEqualTo(invoiceRuleHit2);
    }

    @Test
    void invoiceTest() {
        InvoiceRuleHit invoiceRuleHit = getInvoiceRuleHitRandomSampleGenerator();
        Invoice invoiceBack = getInvoiceRandomSampleGenerator();

        invoiceRuleHit.setInvoice(invoiceBack);
        assertThat(invoiceRuleHit.getInvoice()).isEqualTo(invoiceBack);

        invoiceRuleHit.invoice(null);
        assertThat(invoiceRuleHit.getInvoice()).isNull();
    }

    @Test
    void ruleTest() {
        InvoiceRuleHit invoiceRuleHit = getInvoiceRuleHitRandomSampleGenerator();
        EarningRule earningRuleBack = getEarningRuleRandomSampleGenerator();

        invoiceRuleHit.setRule(earningRuleBack);
        assertThat(invoiceRuleHit.getRule()).isEqualTo(earningRuleBack);

        invoiceRuleHit.rule(null);
        assertThat(invoiceRuleHit.getRule()).isNull();
    }
}
