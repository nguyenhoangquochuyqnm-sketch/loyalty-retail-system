package vn.edu.uit.loyalty.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static vn.edu.uit.loyalty.domain.EarningRuleTestSamples.*;
import static vn.edu.uit.loyalty.domain.ProductCategoryTestSamples.*;

import org.junit.jupiter.api.Test;
import vn.edu.uit.loyalty.web.rest.TestUtil;

class EarningRuleTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(EarningRule.class);
        EarningRule earningRule1 = getEarningRuleSample1();
        EarningRule earningRule2 = new EarningRule();
        assertThat(earningRule1).isNotEqualTo(earningRule2);

        earningRule2.setId(earningRule1.getId());
        assertThat(earningRule1).isEqualTo(earningRule2);

        earningRule2 = getEarningRuleSample2();
        assertThat(earningRule1).isNotEqualTo(earningRule2);
    }

    @Test
    void categoryTest() {
        EarningRule earningRule = getEarningRuleRandomSampleGenerator();
        ProductCategory productCategoryBack = getProductCategoryRandomSampleGenerator();

        earningRule.setCategory(productCategoryBack);
        assertThat(earningRule.getCategory()).isEqualTo(productCategoryBack);

        earningRule.category(null);
        assertThat(earningRule.getCategory()).isNull();
    }
}
