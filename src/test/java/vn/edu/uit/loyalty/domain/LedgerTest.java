package vn.edu.uit.loyalty.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.uit.loyalty.domain.InvoiceTestSamples.*;
import static vn.edu.uit.loyalty.domain.LedgerTestSamples.*;
import static vn.edu.uit.loyalty.domain.LedgerTestSamples.*;
import static vn.edu.uit.loyalty.domain.VoucherTestSamples.*;
import static vn.edu.uit.loyalty.domain.WalletTestSamples.*;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class LedgerTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Ledger.class);
        Ledger ledger1 = getLedgerSample1();
        Ledger ledger2 = new Ledger();
        assertThat(ledger1).isNotEqualTo(ledger2);

        ledger2.setId(ledger1.getId());
        assertThat(ledger1).isEqualTo(ledger2);

        ledger2 = getLedgerSample2();
        assertThat(ledger1).isNotEqualTo(ledger2);
    }

    @Test
    void walletTest() {
        Ledger ledger = getLedgerRandomSampleGenerator();
        Wallet walletBack = getWalletRandomSampleGenerator();

        ledger.setWallet(walletBack);
        assertThat(ledger.getWallet()).isEqualTo(walletBack);

        ledger.wallet(null);
        assertThat(ledger.getWallet()).isNull();
    }

    @Test
    void invoiceTest() {
        Ledger ledger = getLedgerRandomSampleGenerator();
        Invoice invoiceBack = getInvoiceRandomSampleGenerator();

        ledger.setInvoice(invoiceBack);
        assertThat(ledger.getInvoice()).isEqualTo(invoiceBack);

        ledger.invoice(null);
        assertThat(ledger.getInvoice()).isNull();
    }

    @Test
    void voucherTest() {
        Ledger ledger = getLedgerRandomSampleGenerator();
        Voucher voucherBack = getVoucherRandomSampleGenerator();

        ledger.setVoucher(voucherBack);
        assertThat(ledger.getVoucher()).isEqualTo(voucherBack);

        ledger.voucher(null);
        assertThat(ledger.getVoucher()).isNull();
    }

    @Test
    void referenceLedgerTest() {
        Ledger ledger = getLedgerRandomSampleGenerator();
        Ledger ledgerBack = getLedgerRandomSampleGenerator();

        ledger.setReferenceLedger(ledgerBack);
        assertThat(ledger.getReferenceLedger()).isEqualTo(ledgerBack);

        ledger.referenceLedger(null);
        assertThat(ledger.getReferenceLedger()).isNull();
    }
}
