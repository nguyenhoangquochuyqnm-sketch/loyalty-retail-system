package vn.edu.uit.loyalty.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.uit.loyalty.domain.LedgerAllocationTestSamples.*;
import static vn.edu.uit.loyalty.domain.LedgerTestSamples.*;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class LedgerAllocationTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(LedgerAllocation.class);
        LedgerAllocation ledgerAllocation1 = getLedgerAllocationSample1();
        LedgerAllocation ledgerAllocation2 = new LedgerAllocation();
        assertThat(ledgerAllocation1).isNotEqualTo(ledgerAllocation2);

        ledgerAllocation2.setId(ledgerAllocation1.getId());
        assertThat(ledgerAllocation1).isEqualTo(ledgerAllocation2);

        ledgerAllocation2 = getLedgerAllocationSample2();
        assertThat(ledgerAllocation1).isNotEqualTo(ledgerAllocation2);
    }

    @Test
    void spendLedgerTest() {
        LedgerAllocation ledgerAllocation = getLedgerAllocationRandomSampleGenerator();
        Ledger ledgerBack = getLedgerRandomSampleGenerator();

        ledgerAllocation.setSpendLedger(ledgerBack);
        assertThat(ledgerAllocation.getSpendLedger()).isEqualTo(ledgerBack);

        ledgerAllocation.spendLedger(null);
        assertThat(ledgerAllocation.getSpendLedger()).isNull();
    }

    @Test
    void earnLedgerTest() {
        LedgerAllocation ledgerAllocation = getLedgerAllocationRandomSampleGenerator();
        Ledger ledgerBack = getLedgerRandomSampleGenerator();

        ledgerAllocation.setEarnLedger(ledgerBack);
        assertThat(ledgerAllocation.getEarnLedger()).isEqualTo(ledgerBack);

        ledgerAllocation.earnLedger(null);
        assertThat(ledgerAllocation.getEarnLedger()).isNull();
    }
}
