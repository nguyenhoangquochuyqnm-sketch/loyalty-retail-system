package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.EarningRule;
import vn.edu.uit.loyalty.domain.ProductCategory;
import vn.edu.uit.loyalty.domain.enumeration.CategoryStatus;
import vn.edu.uit.loyalty.domain.enumeration.RuleStatus;
import vn.edu.uit.loyalty.repository.EarningRuleRepository;
import vn.edu.uit.loyalty.repository.InvoiceRuleHitRepository;
import vn.edu.uit.loyalty.service.dto.response.EarningRuleResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;

@ExtendWith(MockitoExtension.class)
class EarningRuleServiceTest {

    @Mock
    private EarningRuleRepository earningRuleRepository;

    @Mock
    private InvoiceRuleHitRepository invoiceRuleHitRepository;

    @InjectMocks
    private EarningRuleService earningRuleService;

    @Test
    void getEarningRules_noStatus_returnsAllRulesPaged() {
        ProductCategory beverages = ProductCategory.builder().id(1L).name("Beverages").status(CategoryStatus.ACTIVE).build();
        EarningRule rule = EarningRule.builder()
            .id(2L)
            .name("Happy Hour Beverages")
            .amountPerPoint(new BigDecimal("5000.00"))
            .category(beverages)
            .timeFrom(LocalTime.of(14, 0))
            .timeTo(LocalTime.of(17, 0))
            .validFrom(LocalDate.of(2026, 10, 1))
            .validTo(LocalDate.of(2026, 10, 31))
            .status(RuleStatus.ACTIVE)
            .version(3L)
            .build();

        Page<EarningRule> page = new PageImpl<>(List.of(rule), Pageable.ofSize(20), 1);
        when(earningRuleRepository.findAllWithEagerRelationshipsBy(any(Pageable.class))).thenReturn(page);

        PageResponseDTO<EarningRuleResponseDTO> response = earningRuleService.getEarningRules(null, 1, 20);

        assertThat(response.data()).hasSize(1);
        EarningRuleResponseDTO dto = response.data().get(0);
        assertThat(dto.id()).isEqualTo(2L);
        assertThat(dto.name()).isEqualTo("Happy Hour Beverages");
        assertThat(dto.amountPerPoint()).isEqualByComparingTo(BigDecimal.valueOf(5000));
        assertThat(dto.categoryId()).isEqualTo(1L);
        assertThat(dto.categoryName()).isEqualTo("Beverages");
        assertThat(dto.timeFrom()).isEqualTo(LocalTime.of(14, 0));
        assertThat(dto.timeTo()).isEqualTo(LocalTime.of(17, 0));
        assertThat(dto.validFrom()).isEqualTo(LocalDate.of(2026, 10, 1));
        assertThat(dto.validTo()).isEqualTo(LocalDate.of(2026, 10, 31));
        assertThat(dto.status()).isEqualTo(RuleStatus.ACTIVE);
        assertThat(dto.version()).isEqualTo(3L);

        assertThat(response.pagination().page()).isEqualTo(1);
        assertThat(response.pagination().size()).isEqualTo(20);
        assertThat(response.pagination().totalElements()).isEqualTo(1);
        assertThat(response.pagination().totalPages()).isEqualTo(1);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(earningRuleRepository).findAllWithEagerRelationshipsBy(pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageNumber()).isZero();
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(20);
        assertThat(pageableCaptor.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.ASC, "id"));
    }

    @Test
    void getEarningRules_blankStatus_returnsAllRulesPaged() {
        Page<EarningRule> emptyPage = new PageImpl<>(List.of(), Pageable.ofSize(20), 0);
        when(earningRuleRepository.findAllWithEagerRelationshipsBy(any(Pageable.class))).thenReturn(emptyPage);

        PageResponseDTO<EarningRuleResponseDTO> response = earningRuleService.getEarningRules("   ", 1, 20);

        assertThat(response.data()).isEmpty();
        verify(earningRuleRepository).findAllWithEagerRelationshipsBy(any(Pageable.class));
    }

    @Test
    void getEarningRules_activeStatus_returnsFilteredRules() {
        EarningRule rule = EarningRule.builder()
            .id(1L)
            .name("Base Whole Invoice")
            .amountPerPoint(new BigDecimal("10000.00"))
            .validFrom(LocalDate.of(2026, 1, 1))
            .validTo(LocalDate.of(2026, 12, 31))
            .status(RuleStatus.ACTIVE)
            .build();

        Page<EarningRule> page = new PageImpl<>(List.of(rule), Pageable.ofSize(20), 1);
        when(earningRuleRepository.findByStatus(eq(RuleStatus.ACTIVE), any(Pageable.class))).thenReturn(page);

        PageResponseDTO<EarningRuleResponseDTO> response = earningRuleService.getEarningRules(" active ", 1, 20);

        assertThat(response.data()).hasSize(1);
        EarningRuleResponseDTO dto = response.data().get(0);
        assertThat(dto.categoryId()).isNull();
        assertThat(dto.categoryName()).isNull();
        assertThat(dto.timeFrom()).isNull();
        assertThat(dto.timeTo()).isNull();
        assertThat(dto.version()).isZero();
        verify(earningRuleRepository).findByStatus(eq(RuleStatus.ACTIVE), any(Pageable.class));
    }

    @Test
    void getEarningRules_inactiveStatus_returnsFilteredRules() {
        EarningRule rule = EarningRule.builder()
            .id(5L)
            .name("Expired Promo")
            .amountPerPoint(new BigDecimal("5000.00"))
            .validFrom(LocalDate.of(2025, 1, 1))
            .validTo(LocalDate.of(2025, 12, 31))
            .status(RuleStatus.INACTIVE)
            .version(1L)
            .build();

        Page<EarningRule> page = new PageImpl<>(List.of(rule), Pageable.ofSize(20), 1);
        when(earningRuleRepository.findByStatus(eq(RuleStatus.INACTIVE), any(Pageable.class))).thenReturn(page);

        PageResponseDTO<EarningRuleResponseDTO> response = earningRuleService.getEarningRules("INACTIVE", 1, 20);

        assertThat(response.data()).hasSize(1);
        assertThat(response.data().get(0).status()).isEqualTo(RuleStatus.INACTIVE);
        verify(earningRuleRepository).findByStatus(eq(RuleStatus.INACTIVE), any(Pageable.class));
    }

    @Test
    void getEarningRules_paginationBoundsClamped() {
        Page<EarningRule> emptyPage = new PageImpl<>(List.of(), Pageable.ofSize(100), 0);
        when(earningRuleRepository.findAllWithEagerRelationshipsBy(any(Pageable.class))).thenReturn(emptyPage);

        PageResponseDTO<EarningRuleResponseDTO> response = earningRuleService.getEarningRules(null, -3, 250);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(earningRuleRepository).findAllWithEagerRelationshipsBy(pageableCaptor.capture());

        assertThat(pageableCaptor.getValue().getPageNumber()).isZero();
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(100);
        assertThat(response.pagination().page()).isEqualTo(1);
        assertThat(response.pagination().size()).isEqualTo(100);
    }

    @Test
    void getEarningRules_invalidStatus_throwsBadRequest() {
        assertThatThrownBy(() -> earningRuleService.getEarningRules("ARCHIVED", 1, 20))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVALID_STATUS);
            });

        verifyNoInteractions(earningRuleRepository);
    }
}
