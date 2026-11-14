package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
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
import vn.edu.uit.loyalty.repository.ProductCategoryRepository;
import vn.edu.uit.loyalty.service.dto.request.CreateEarningRuleRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.EarningRuleResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;

@ExtendWith(MockitoExtension.class)
class EarningRuleServiceTest {

    @Mock
    private EarningRuleRepository earningRuleRepository;

    @Mock
    private InvoiceRuleHitRepository invoiceRuleHitRepository;

    @Mock
    private ProductCategoryRepository productCategoryRepository;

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

    @Test
    void createEarningRule_wholeInvoiceAllDay_success() {
        CreateEarningRuleRequestDTO request = new CreateEarningRuleRequestDTO(
            "  Base Whole Invoice  ",
            new BigDecimal("10000"),
            null,
            null,
            null,
            LocalDate.of(2026, 10, 1),
            LocalDate.of(2026, 10, 31)
        );

        when(earningRuleRepository.findByStatus(RuleStatus.ACTIVE)).thenReturn(List.of());
        when(earningRuleRepository.saveAndFlush(any(EarningRule.class))).thenAnswer(invocation -> {
            EarningRule rule = invocation.getArgument(0);
            rule.setId(10L);
            rule.setVersion(0L);
            return rule;
        });

        EarningRuleResponseDTO response = earningRuleService.createEarningRule(request);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.name()).isEqualTo("Base Whole Invoice");
        assertThat(response.amountPerPoint()).isEqualByComparingTo(BigDecimal.valueOf(10000));
        assertThat(response.categoryId()).isNull();
        assertThat(response.categoryName()).isNull();
        assertThat(response.timeFrom()).isNull();
        assertThat(response.timeTo()).isNull();
        assertThat(response.validFrom()).isEqualTo(LocalDate.of(2026, 10, 1));
        assertThat(response.validTo()).isEqualTo(LocalDate.of(2026, 10, 31));
        assertThat(response.status()).isEqualTo(RuleStatus.ACTIVE);
        assertThat(response.version()).isZero();

        verifyNoInteractions(productCategoryRepository);
        ArgumentCaptor<EarningRule> ruleCaptor = ArgumentCaptor.forClass(EarningRule.class);
        verify(earningRuleRepository).saveAndFlush(ruleCaptor.capture());
        assertThat(ruleCaptor.getValue().getStatus()).isEqualTo(RuleStatus.ACTIVE);
    }

    @Test
    void createEarningRule_withActiveCategoryAndNonOverlappingActiveRules_success() {
        ProductCategory beverages = ProductCategory.builder().id(1L).name("Beverages").status(CategoryStatus.ACTIVE).build();
        ProductCategory snacks = ProductCategory.builder().id(2L).name("Snacks").status(CategoryStatus.ACTIVE).build();

        EarningRule differentCategoryAllDay = EarningRule.builder()
            .id(1L)
            .name("Snacks All Day")
            .amountPerPoint(BigDecimal.valueOf(10000))
            .category(snacks)
            .validFrom(LocalDate.of(2026, 10, 1))
            .validTo(LocalDate.of(2026, 10, 31))
            .status(RuleStatus.ACTIVE)
            .build();
        EarningRule sameCategoryDisjointDates = EarningRule.builder()
            .id(2L)
            .name("Beverages November")
            .amountPerPoint(BigDecimal.valueOf(5000))
            .category(beverages)
            .validFrom(LocalDate.of(2026, 11, 1))
            .validTo(LocalDate.of(2026, 11, 30))
            .status(RuleStatus.ACTIVE)
            .build();
        EarningRule sameCategoryAdjacentWindow = EarningRule.builder()
            .id(3L)
            .name("Beverages Evening")
            .amountPerPoint(BigDecimal.valueOf(5000))
            .category(beverages)
            .timeFrom(LocalTime.of(17, 0))
            .timeTo(LocalTime.of(20, 0))
            .validFrom(LocalDate.of(2026, 10, 1))
            .validTo(LocalDate.of(2026, 10, 31))
            .status(RuleStatus.ACTIVE)
            .build();
        EarningRule sameCategoryNonOverlappingOvernight = EarningRule.builder()
            .id(4L)
            .name("Beverages Overnight")
            .amountPerPoint(BigDecimal.valueOf(5000))
            .category(beverages)
            .timeFrom(LocalTime.of(22, 0))
            .timeTo(LocalTime.of(14, 0))
            .validFrom(LocalDate.of(2026, 10, 1))
            .validTo(LocalDate.of(2026, 10, 31))
            .status(RuleStatus.ACTIVE)
            .build();

        CreateEarningRuleRequestDTO request = new CreateEarningRuleRequestDTO(
            "Happy Hour Beverages",
            new BigDecimal("5000.00"),
            1L,
            LocalTime.of(14, 0),
            LocalTime.of(17, 0),
            LocalDate.of(2026, 10, 1),
            LocalDate.of(2026, 10, 31)
        );

        when(productCategoryRepository.findById(1L)).thenReturn(Optional.of(beverages));
        when(earningRuleRepository.findByStatus(RuleStatus.ACTIVE)).thenReturn(
            List.of(differentCategoryAllDay, sameCategoryDisjointDates, sameCategoryAdjacentWindow, sameCategoryNonOverlappingOvernight)
        );
        when(earningRuleRepository.saveAndFlush(any(EarningRule.class))).thenAnswer(invocation -> {
            EarningRule rule = invocation.getArgument(0);
            rule.setId(5L);
            rule.setVersion(0L);
            return rule;
        });

        EarningRuleResponseDTO response = earningRuleService.createEarningRule(request);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.categoryId()).isEqualTo(1L);
        assertThat(response.categoryName()).isEqualTo("Beverages");
        assertThat(response.timeFrom()).isEqualTo(LocalTime.of(14, 0));
        assertThat(response.timeTo()).isEqualTo(LocalTime.of(17, 0));
        assertThat(response.amountPerPoint()).isEqualByComparingTo(BigDecimal.valueOf(5000));
        verify(earningRuleRepository).saveAndFlush(any(EarningRule.class));
    }

    @Test
    void createEarningRule_validToBeforeValidFrom_throwsValidationError() {
        CreateEarningRuleRequestDTO request = new CreateEarningRuleRequestDTO(
            "Invalid Date Rule",
            BigDecimal.valueOf(10000),
            null,
            null,
            null,
            LocalDate.of(2026, 10, 31),
            LocalDate.of(2026, 10, 1)
        );

        assertThatThrownBy(() -> earningRuleService.createEarningRule(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
            });

        verifyNoInteractions(productCategoryRepository, earningRuleRepository);
    }

    @Test
    void createEarningRule_incompleteOrEqualTimeWindow_throwsValidationError() {
        CreateEarningRuleRequestDTO onlyFrom = new CreateEarningRuleRequestDTO(
            "Only Start Time",
            BigDecimal.valueOf(10000),
            null,
            LocalTime.of(14, 0),
            null,
            LocalDate.of(2026, 10, 1),
            LocalDate.of(2026, 10, 31)
        );
        CreateEarningRuleRequestDTO onlyTo = new CreateEarningRuleRequestDTO(
            "Only End Time",
            BigDecimal.valueOf(10000),
            null,
            null,
            LocalTime.of(17, 0),
            LocalDate.of(2026, 10, 1),
            LocalDate.of(2026, 10, 31)
        );
        CreateEarningRuleRequestDTO equalTimes = new CreateEarningRuleRequestDTO(
            "Equal Times",
            BigDecimal.valueOf(10000),
            null,
            LocalTime.of(14, 0),
            LocalTime.of(14, 0),
            LocalDate.of(2026, 10, 1),
            LocalDate.of(2026, 10, 31)
        );

        for (CreateEarningRuleRequestDTO invalidRequest : List.of(onlyFrom, onlyTo, equalTimes)) {
            assertThatThrownBy(() -> earningRuleService.createEarningRule(invalidRequest))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
                });
        }

        verifyNoInteractions(productCategoryRepository, earningRuleRepository);
    }

    @Test
    void createEarningRule_categoryNotFoundOrInactive_throwsValidationError() {
        ProductCategory inactiveCategory = ProductCategory.builder().id(1L).name("Beverages").status(CategoryStatus.INACTIVE).build();
        when(productCategoryRepository.findById(99L)).thenReturn(Optional.empty());
        when(productCategoryRepository.findById(1L)).thenReturn(Optional.of(inactiveCategory));

        CreateEarningRuleRequestDTO missingCatRequest = new CreateEarningRuleRequestDTO(
            "Missing Category",
            BigDecimal.valueOf(5000),
            99L,
            null,
            null,
            LocalDate.of(2026, 10, 1),
            LocalDate.of(2026, 10, 31)
        );
        CreateEarningRuleRequestDTO inactiveCatRequest = new CreateEarningRuleRequestDTO(
            "Inactive Category",
            BigDecimal.valueOf(5000),
            1L,
            null,
            null,
            LocalDate.of(2026, 10, 1),
            LocalDate.of(2026, 10, 31)
        );

        for (CreateEarningRuleRequestDTO invalidRequest : List.of(missingCatRequest, inactiveCatRequest)) {
            assertThatThrownBy(() -> earningRuleService.createEarningRule(invalidRequest))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
                });
        }

        verifyNoInteractions(earningRuleRepository);
    }

    @Test
    void createEarningRule_overlappingAllDayWholeInvoiceRule_throwsConflict() {
        EarningRule existingAllDay = EarningRule.builder()
            .id(1L)
            .name("Whole Invoice All Day")
            .amountPerPoint(BigDecimal.valueOf(10000))
            .validFrom(LocalDate.of(2026, 10, 1))
            .validTo(LocalDate.of(2026, 10, 15))
            .status(RuleStatus.ACTIVE)
            .build();

        CreateEarningRuleRequestDTO request = new CreateEarningRuleRequestDTO(
            "Boundary Day Afternoon",
            BigDecimal.valueOf(5000),
            null,
            LocalTime.of(14, 0),
            LocalTime.of(17, 0),
            LocalDate.of(2026, 10, 15),
            LocalDate.of(2026, 10, 31)
        );

        when(earningRuleRepository.findByStatus(RuleStatus.ACTIVE)).thenReturn(List.of(existingAllDay));

        assertThatThrownBy(() -> earningRuleService.createEarningRule(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.OVERLAPPING_RULE);
            });

        verify(earningRuleRepository, never()).saveAndFlush(any());
    }

    @Test
    void createEarningRule_overlappingStandardOrOvernightTimeWindow_throwsConflict() {
        ProductCategory beverages = ProductCategory.builder().id(1L).name("Beverages").status(CategoryStatus.ACTIVE).build();
        when(productCategoryRepository.findById(1L)).thenReturn(Optional.of(beverages));

        EarningRule overnightExisting = EarningRule.builder()
            .id(2L)
            .name("Late Night Beverages")
            .amountPerPoint(BigDecimal.valueOf(5000))
            .category(beverages)
            .timeFrom(LocalTime.of(22, 0))
            .timeTo(LocalTime.of(2, 0))
            .validFrom(LocalDate.of(2026, 10, 1))
            .validTo(LocalDate.of(2026, 10, 31))
            .status(RuleStatus.ACTIVE)
            .build();

        when(earningRuleRepository.findByStatus(RuleStatus.ACTIVE)).thenReturn(List.of(overnightExisting));

        CreateEarningRuleRequestDTO overlappingMorning = new CreateEarningRuleRequestDTO(
            "After Midnight Beverages",
            BigDecimal.valueOf(4000),
            1L,
            LocalTime.of(1, 0),
            LocalTime.of(3, 0),
            LocalDate.of(2026, 10, 10),
            LocalDate.of(2026, 10, 20)
        );

        assertThatThrownBy(() -> earningRuleService.createEarningRule(overlappingMorning))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.OVERLAPPING_RULE);
            });

        verify(earningRuleRepository, never()).saveAndFlush(any());
    }
}
