package vn.edu.uit.loyalty.service.mapper;

import static vn.edu.uit.loyalty.domain.InvoiceRuleHitAsserts.*;
import static vn.edu.uit.loyalty.domain.InvoiceRuleHitTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InvoiceRuleHitMapperTest {

    private InvoiceRuleHitMapper invoiceRuleHitMapper;

    @BeforeEach
    void setUp() {
        invoiceRuleHitMapper = new InvoiceRuleHitMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getInvoiceRuleHitSample1();
        var actual = invoiceRuleHitMapper.toEntity(invoiceRuleHitMapper.toDto(expected));
        assertInvoiceRuleHitAllPropertiesEquals(expected, actual);
    }
}
