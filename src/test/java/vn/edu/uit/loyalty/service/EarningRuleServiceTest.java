package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mockStatic;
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
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.EarningRule;
import vn.edu.uit.loyalty.domain.ProductCategory;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.CategoryStatus;
import vn.edu.uit.loyalty.domain.enumeration.RuleStatus;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.EarningRuleRepository;
import vn.edu.uit.loyalty.repository.InvoiceRuleHitRepository;
import vn.edu.uit.loyalty.repository.ProductCategoryRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.request.CreateEarningRuleRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateEarningRuleRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateEarningRuleStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.EarningRuleResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.EarningRuleStatusResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class EarningRuleServiceTest {

    @Mock
    private EarningRuleRepository earningRuleRepository;

    @Mock
    private InvoiceRuleHitRepository invoiceRuleHitRepository;

    @Mock
    private ProductCategoryRepository productCategoryRepository;

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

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

    @Test
    void updateEarningRule_activeRule_updatesFieldsLogsAuditAndExcludesSelf() {
        ProductCategory beverages = ProductCategory.builder().id(1L).name("Beverages").status(CategoryStatus.ACTIVE).build();
        ProductCategory snacks = ProductCategory.builder().id(2L).name("Snacks").status(CategoryStatus.ACTIVE).build();
        UserAccount actor = UserAccount.builder().id(99L).email("admin@loyalty.vn").build();

        EarningRule existing = EarningRule.builder()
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

        EarningRule otherNonOverlappingRule = EarningRule.builder()
            .id(8L)
            .name("Morning Snacks")
            .amountPerPoint(new BigDecimal("8000.00"))
            .category(snacks)
            .timeFrom(LocalTime.of(8, 0))
            .timeTo(LocalTime.of(12, 0))
            .validFrom(LocalDate.of(2026, 10, 1))
            .validTo(LocalDate.of(2026, 10, 31))
            .status(RuleStatus.ACTIVE)
            .version(1L)
            .build();

        UpdateEarningRuleRequestDTO request = new UpdateEarningRuleRequestDTO(
            "  Happy Hour Snacks  ",
            new BigDecimal("4000"),
            2L,
            LocalTime.of(15, 0),
            LocalTime.of(18, 0),
            LocalDate.of(2026, 10, 5),
            LocalDate.of(2026, 10, 25),
            3L
        );

        when(earningRuleRepository.findOneWithEagerRelationshipsById(2L)).thenReturn(Optional.of(existing));
        when(productCategoryRepository.findById(2L)).thenReturn(Optional.of(snacks));
        when(earningRuleRepository.findByStatus(RuleStatus.ACTIVE)).thenReturn(List.of(existing, otherNonOverlappingRule));
        when(earningRuleRepository.saveAndFlush(existing)).thenAnswer(invocation -> {
            EarningRule rule = invocation.getArgument(0);
            rule.setVersion(4L);
            return rule;
        });
        when(userAccountRepository.findById(99L)).thenReturn(Optional.of(actor));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(99L));

            EarningRuleResponseDTO response = earningRuleService.updateEarningRule(2L, request);

            assertThat(response.id()).isEqualTo(2L);
            assertThat(response.name()).isEqualTo("Happy Hour Snacks");
            assertThat(response.amountPerPoint()).isEqualByComparingTo(BigDecimal.valueOf(4000));
            assertThat(response.categoryId()).isEqualTo(2L);
            assertThat(response.categoryName()).isEqualTo("Snacks");
            assertThat(response.timeFrom()).isEqualTo(LocalTime.of(15, 0));
            assertThat(response.timeTo()).isEqualTo(LocalTime.of(18, 0));
            assertThat(response.validFrom()).isEqualTo(LocalDate.of(2026, 10, 5));
            assertThat(response.validTo()).isEqualTo(LocalDate.of(2026, 10, 25));
            assertThat(response.status()).isEqualTo(RuleStatus.ACTIVE);
            assertThat(response.version()).isEqualTo(4L);

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(logCaptor.capture());
            AuditLog auditLog = logCaptor.getValue();
            assertThat(auditLog.getAction()).isEqualTo("EARNING_RULE_UPDATED");
            assertThat(auditLog.getEntityType()).isEqualTo("EARNING_RULE");
            assertThat(auditLog.getEntityId()).isEqualTo(2L);
            assertThat(auditLog.getOldValue()).contains("Happy Hour Beverages", "categoryId=1", "14:00", "17:00");
            assertThat(auditLog.getNewValue()).contains("Happy Hour Snacks", "categoryId=2", "15:00", "18:00");
            assertThat(auditLog.getActor()).isEqualTo(actor);
            assertThat(auditLog.getCreatedAt()).isNotNull();
        }
    }

    @Test
    void updateEarningRule_inactiveRule_skipsOverlapCheckAndWritesAuditWithNullActor() {
        ProductCategory beverages = ProductCategory.builder().id(1L).name("Beverages").status(CategoryStatus.ACTIVE).build();
        EarningRule existing = EarningRule.builder()
            .id(5L)
            .name("Old Rule")
            .amountPerPoint(new BigDecimal("10000.00"))
            .category(beverages)
            .timeFrom(LocalTime.of(9, 0))
            .timeTo(LocalTime.of(12, 0))
            .validFrom(LocalDate.of(2026, 1, 1))
            .validTo(LocalDate.of(2026, 1, 31))
            .status(RuleStatus.INACTIVE)
            .version(null)
            .build();

        UpdateEarningRuleRequestDTO request = new UpdateEarningRuleRequestDTO(
            "Updated Inactive Whole Invoice",
            new BigDecimal("15000"),
            null,
            null,
            null,
            LocalDate.of(2026, 2, 1),
            LocalDate.of(2026, 2, 28),
            0L
        );

        when(earningRuleRepository.findOneWithEagerRelationshipsById(5L)).thenReturn(Optional.of(existing));
        when(earningRuleRepository.saveAndFlush(existing)).thenAnswer(invocation -> {
            EarningRule rule = invocation.getArgument(0);
            rule.setVersion(1L);
            return rule;
        });

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.empty());
            mockedSecurity.when(SecurityUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            EarningRuleResponseDTO response = earningRuleService.updateEarningRule(5L, request);

            assertThat(response.id()).isEqualTo(5L);
            assertThat(response.name()).isEqualTo("Updated Inactive Whole Invoice");
            assertThat(response.amountPerPoint()).isEqualByComparingTo(BigDecimal.valueOf(15000));
            assertThat(response.categoryId()).isNull();
            assertThat(response.categoryName()).isNull();
            assertThat(response.timeFrom()).isNull();
            assertThat(response.timeTo()).isNull();
            assertThat(response.status()).isEqualTo(RuleStatus.INACTIVE);
            assertThat(response.version()).isEqualTo(1L);

            verify(earningRuleRepository, never()).findByStatus(any());
            verifyNoInteractions(productCategoryRepository);

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(logCaptor.capture());
            assertThat(logCaptor.getValue().getActor()).isNull();
            assertThat(logCaptor.getValue().getOldValue()).contains("Old Rule", "categoryId=1");
            assertThat(logCaptor.getValue().getNewValue()).contains("Updated Inactive Whole Invoice", "categoryId=null");
        }
    }

    @Test
    void updateEarningRule_notFound_throwsResourceNotFound() {
        when(earningRuleRepository.findOneWithEagerRelationshipsById(99L)).thenReturn(Optional.empty());

        UpdateEarningRuleRequestDTO request = new UpdateEarningRuleRequestDTO(
            "Missing Rule",
            BigDecimal.valueOf(10000),
            null,
            null,
            null,
            LocalDate.of(2026, 10, 1),
            LocalDate.of(2026, 10, 31),
            0L
        );

        assertThatThrownBy(() -> earningRuleService.updateEarningRule(99L, request)).isInstanceOf(ResourceNotFoundException.class);

        verify(earningRuleRepository, never()).saveAndFlush(any());
        verifyNoInteractions(productCategoryRepository, auditLogRepository);
    }

    @Test
    void updateEarningRule_versionMismatch_throwsVersionConflict() {
        EarningRule existing = EarningRule.builder()
            .id(2L)
            .name("Happy Hour Beverages")
            .amountPerPoint(BigDecimal.valueOf(5000))
            .validFrom(LocalDate.of(2026, 10, 1))
            .validTo(LocalDate.of(2026, 10, 31))
            .status(RuleStatus.ACTIVE)
            .version(3L)
            .build();

        when(earningRuleRepository.findOneWithEagerRelationshipsById(2L)).thenReturn(Optional.of(existing));

        UpdateEarningRuleRequestDTO request = new UpdateEarningRuleRequestDTO(
            "Updated Name",
            BigDecimal.valueOf(6000),
            null,
            null,
            null,
            LocalDate.of(2026, 10, 1),
            LocalDate.of(2026, 10, 31),
            2L
        );

        assertThatThrownBy(() -> earningRuleService.updateEarningRule(2L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VERSION_CONFLICT);
            });

        verify(earningRuleRepository, never()).saveAndFlush(any());
        verifyNoInteractions(productCategoryRepository, auditLogRepository);
    }

    @Test
    void updateEarningRule_optimisticLockingFailureOnFlush_throwsVersionConflict() {
        EarningRule existing = EarningRule.builder()
            .id(2L)
            .name("Happy Hour Beverages")
            .amountPerPoint(BigDecimal.valueOf(5000))
            .validFrom(LocalDate.of(2026, 10, 1))
            .validTo(LocalDate.of(2026, 10, 31))
            .status(RuleStatus.ACTIVE)
            .version(3L)
            .build();

        when(earningRuleRepository.findOneWithEagerRelationshipsById(2L)).thenReturn(Optional.of(existing));
        when(earningRuleRepository.findByStatus(RuleStatus.ACTIVE)).thenReturn(List.of(existing));
        when(earningRuleRepository.saveAndFlush(existing)).thenThrow(new OptimisticLockingFailureException("stale version"));

        UpdateEarningRuleRequestDTO request = new UpdateEarningRuleRequestDTO(
            "Updated Name",
            BigDecimal.valueOf(6000),
            null,
            null,
            null,
            LocalDate.of(2026, 10, 1),
            LocalDate.of(2026, 10, 31),
            3L
        );

        assertThatThrownBy(() -> earningRuleService.updateEarningRule(2L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VERSION_CONFLICT);
            });

        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void updateEarningRule_invalidScheduleOrInactiveCategory_throwsValidationError() {
        EarningRule existing = EarningRule.builder()
            .id(2L)
            .name("Base Rule")
            .amountPerPoint(BigDecimal.valueOf(10000))
            .validFrom(LocalDate.of(2026, 10, 1))
            .validTo(LocalDate.of(2026, 10, 31))
            .status(RuleStatus.ACTIVE)
            .version(1L)
            .build();
        ProductCategory inactiveCategory = ProductCategory.builder().id(9L).name("Disabled").status(CategoryStatus.INACTIVE).build();

        when(earningRuleRepository.findOneWithEagerRelationshipsById(2L)).thenReturn(Optional.of(existing));
        when(productCategoryRepository.findById(9L)).thenReturn(Optional.of(inactiveCategory));

        UpdateEarningRuleRequestDTO invertedDates = new UpdateEarningRuleRequestDTO(
            "Inverted Dates",
            BigDecimal.valueOf(5000),
            null,
            null,
            null,
            LocalDate.of(2026, 10, 31),
            LocalDate.of(2026, 10, 1),
            1L
        );
        UpdateEarningRuleRequestDTO incompleteTime = new UpdateEarningRuleRequestDTO(
            "Incomplete Time",
            BigDecimal.valueOf(5000),
            null,
            LocalTime.of(14, 0),
            null,
            LocalDate.of(2026, 10, 1),
            LocalDate.of(2026, 10, 31),
            1L
        );
        UpdateEarningRuleRequestDTO inactiveCategoryRequest = new UpdateEarningRuleRequestDTO(
            "Inactive Category",
            BigDecimal.valueOf(5000),
            9L,
            null,
            null,
            LocalDate.of(2026, 10, 1),
            LocalDate.of(2026, 10, 31),
            1L
        );

        for (UpdateEarningRuleRequestDTO invalid : List.of(invertedDates, incompleteTime, inactiveCategoryRequest)) {
            assertThatThrownBy(() -> earningRuleService.updateEarningRule(2L, invalid))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
                });
        }

        verify(earningRuleRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void updateEarningRule_overlappingOtherActiveRule_throwsConflict() {
        ProductCategory beverages = ProductCategory.builder().id(1L).name("Beverages").status(CategoryStatus.ACTIVE).build();
        EarningRule existing = EarningRule.builder()
            .id(2L)
            .name("Morning Beverages")
            .amountPerPoint(BigDecimal.valueOf(5000))
            .category(beverages)
            .timeFrom(LocalTime.of(8, 0))
            .timeTo(LocalTime.of(11, 0))
            .validFrom(LocalDate.of(2026, 10, 1))
            .validTo(LocalDate.of(2026, 10, 31))
            .status(RuleStatus.ACTIVE)
            .version(2L)
            .build();
        EarningRule conflictingOtherRule = EarningRule.builder()
            .id(7L)
            .name("Afternoon Beverages")
            .amountPerPoint(BigDecimal.valueOf(4000))
            .category(beverages)
            .timeFrom(LocalTime.of(14, 0))
            .timeTo(LocalTime.of(17, 0))
            .validFrom(LocalDate.of(2026, 10, 10))
            .validTo(LocalDate.of(2026, 10, 20))
            .status(RuleStatus.ACTIVE)
            .version(1L)
            .build();

        when(earningRuleRepository.findOneWithEagerRelationshipsById(2L)).thenReturn(Optional.of(existing));
        when(productCategoryRepository.findById(1L)).thenReturn(Optional.of(beverages));
        when(earningRuleRepository.findByStatus(RuleStatus.ACTIVE)).thenReturn(List.of(existing, conflictingOtherRule));

        UpdateEarningRuleRequestDTO request = new UpdateEarningRuleRequestDTO(
            "Shifted Into Afternoon",
            BigDecimal.valueOf(5000),
            1L,
            LocalTime.of(16, 0),
            LocalTime.of(19, 0),
            LocalDate.of(2026, 10, 1),
            LocalDate.of(2026, 10, 31),
            2L
        );

        assertThatThrownBy(() -> earningRuleService.updateEarningRule(2L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.OVERLAPPING_RULE);
            });

        verify(earningRuleRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void updateEarningRuleStatus_deactivate_skipsOverlapCheckUpdatesStatusAndWritesAuditLog() {
        ProductCategory beverages = ProductCategory.builder().id(1L).name("Beverages").status(CategoryStatus.ACTIVE).build();
        UserAccount actor = UserAccount.builder().id(99L).email("admin@loyalty.vn").build();
        EarningRule existing = EarningRule.builder()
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

        when(earningRuleRepository.findOneWithEagerRelationshipsById(2L)).thenReturn(Optional.of(existing));
        when(earningRuleRepository.saveAndFlush(existing)).thenReturn(existing);
        when(userAccountRepository.findById(99L)).thenReturn(Optional.of(actor));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(99L));

            EarningRuleStatusResponseDTO response = earningRuleService.updateEarningRuleStatus(
                2L,
                new UpdateEarningRuleStatusRequestDTO(RuleStatus.INACTIVE)
            );

            assertThat(response).isEqualTo(new EarningRuleStatusResponseDTO(2L, RuleStatus.INACTIVE));
            assertThat(existing.getStatus()).isEqualTo(RuleStatus.INACTIVE);
            verify(earningRuleRepository, never()).findByStatus(any());

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(logCaptor.capture());
            AuditLog auditLog = logCaptor.getValue();
            assertThat(auditLog.getAction()).isEqualTo("EARNING_RULE_STATUS_UPDATED");
            assertThat(auditLog.getEntityType()).isEqualTo("EARNING_RULE");
            assertThat(auditLog.getEntityId()).isEqualTo(2L);
            assertThat(auditLog.getOldValue()).isEqualTo("ACTIVE");
            assertThat(auditLog.getNewValue()).isEqualTo("INACTIVE");
            assertThat(auditLog.getActor()).isEqualTo(actor);
            assertThat(auditLog.getCreatedAt()).isNotNull();
        }
    }

    @Test
    void updateEarningRuleStatus_activateWithNoOverlap_updatesStatusAndWritesAuditLog() {
        ProductCategory beverages = ProductCategory.builder().id(1L).name("Beverages").status(CategoryStatus.ACTIVE).build();
        ProductCategory snacks = ProductCategory.builder().id(2L).name("Snacks").status(CategoryStatus.ACTIVE).build();

        EarningRule existing = EarningRule.builder()
            .id(2L)
            .name("Happy Hour Beverages")
            .amountPerPoint(new BigDecimal("5000.00"))
            .category(beverages)
            .timeFrom(LocalTime.of(14, 0))
            .timeTo(LocalTime.of(17, 0))
            .validFrom(LocalDate.of(2026, 10, 1))
            .validTo(LocalDate.of(2026, 10, 31))
            .status(RuleStatus.INACTIVE)
            .version(3L)
            .build();
        EarningRule otherSnacksRule = EarningRule.builder()
            .id(9L)
            .name("Snacks All Day")
            .amountPerPoint(new BigDecimal("10000.00"))
            .category(snacks)
            .validFrom(LocalDate.of(2026, 10, 1))
            .validTo(LocalDate.of(2026, 10, 31))
            .status(RuleStatus.ACTIVE)
            .build();

        when(earningRuleRepository.findOneWithEagerRelationshipsById(2L)).thenReturn(Optional.of(existing));
        when(earningRuleRepository.findByStatus(RuleStatus.ACTIVE)).thenReturn(List.of(existing, otherSnacksRule));
        when(earningRuleRepository.saveAndFlush(existing)).thenReturn(existing);

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.empty());
            mockedSecurity.when(SecurityUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            EarningRuleStatusResponseDTO response = earningRuleService.updateEarningRuleStatus(
                2L,
                new UpdateEarningRuleStatusRequestDTO(RuleStatus.ACTIVE)
            );

            assertThat(response).isEqualTo(new EarningRuleStatusResponseDTO(2L, RuleStatus.ACTIVE));
            assertThat(existing.getStatus()).isEqualTo(RuleStatus.ACTIVE);
            verify(earningRuleRepository).findByStatus(RuleStatus.ACTIVE);

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(logCaptor.capture());
            AuditLog auditLog = logCaptor.getValue();
            assertThat(auditLog.getAction()).isEqualTo("EARNING_RULE_STATUS_UPDATED");
            assertThat(auditLog.getEntityType()).isEqualTo("EARNING_RULE");
            assertThat(auditLog.getOldValue()).isEqualTo("INACTIVE");
            assertThat(auditLog.getNewValue()).isEqualTo("ACTIVE");
            assertThat(auditLog.getActor()).isNull();
        }
    }

    @Test
    void updateEarningRuleStatus_activateOverlappingRule_throwsConflict() {
        EarningRule existing = EarningRule.builder()
            .id(2L)
            .name("Inactive Whole Invoice Morning")
            .amountPerPoint(BigDecimal.valueOf(5000))
            .timeFrom(LocalTime.of(9, 0))
            .timeTo(LocalTime.of(12, 0))
            .validFrom(LocalDate.of(2026, 10, 1))
            .validTo(LocalDate.of(2026, 10, 31))
            .status(RuleStatus.INACTIVE)
            .build();
        EarningRule activeAllDayRule = EarningRule.builder()
            .id(7L)
            .name("Active Whole Invoice All Day")
            .amountPerPoint(BigDecimal.valueOf(10000))
            .validFrom(LocalDate.of(2026, 10, 15))
            .validTo(LocalDate.of(2026, 10, 20))
            .status(RuleStatus.ACTIVE)
            .build();

        when(earningRuleRepository.findOneWithEagerRelationshipsById(2L)).thenReturn(Optional.of(existing));
        when(earningRuleRepository.findByStatus(RuleStatus.ACTIVE)).thenReturn(List.of(activeAllDayRule));

        assertThatThrownBy(() -> earningRuleService.updateEarningRuleStatus(2L, new UpdateEarningRuleStatusRequestDTO(RuleStatus.ACTIVE)))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.OVERLAPPING_RULE);
            });

        verify(earningRuleRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void updateEarningRuleStatus_notFound_throwsResourceNotFound() {
        when(earningRuleRepository.findOneWithEagerRelationshipsById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
            earningRuleService.updateEarningRuleStatus(99L, new UpdateEarningRuleStatusRequestDTO(RuleStatus.INACTIVE))
        ).isInstanceOf(ResourceNotFoundException.class);

        verify(earningRuleRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void deleteEarningRule_noHistory_deletesRuleAndWritesAuditLog() {
        ProductCategory beverages = ProductCategory.builder().id(1L).name("Beverages").status(CategoryStatus.ACTIVE).build();
        UserAccount actor = UserAccount.builder().id(99L).email("admin@loyalty.vn").build();
        EarningRule existing = EarningRule.builder()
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

        when(earningRuleRepository.findOneWithEagerRelationshipsById(2L)).thenReturn(Optional.of(existing));
        when(invoiceRuleHitRepository.existsByRuleId(2L)).thenReturn(false);
        when(userAccountRepository.findById(99L)).thenReturn(Optional.of(actor));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(99L));

            earningRuleService.deleteEarningRule(2L);

            verify(earningRuleRepository).delete(existing);
            verify(earningRuleRepository).flush();

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(logCaptor.capture());
            AuditLog auditLog = logCaptor.getValue();
            assertThat(auditLog.getAction()).isEqualTo("EARNING_RULE_DELETED");
            assertThat(auditLog.getEntityType()).isEqualTo("EARNING_RULE");
            assertThat(auditLog.getEntityId()).isEqualTo(2L);
            assertThat(auditLog.getOldValue()).contains("Happy Hour Beverages", "categoryId=1");
            assertThat(auditLog.getNewValue()).isNull();
            assertThat(auditLog.getActor()).isEqualTo(actor);
            assertThat(auditLog.getCreatedAt()).isNotNull();
        }
    }

    @Test
    void deleteEarningRule_notFound_throwsResourceNotFound() {
        when(earningRuleRepository.findOneWithEagerRelationshipsById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> earningRuleService.deleteEarningRule(99L)).isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(invoiceRuleHitRepository, auditLogRepository);
        verify(earningRuleRepository, never()).delete(any(EarningRule.class));
    }

    @Test
    void deleteEarningRule_hasHistory_throwsConflict() {
        EarningRule existing = EarningRule.builder()
            .id(2L)
            .name("Used Rule")
            .amountPerPoint(BigDecimal.valueOf(5000))
            .validFrom(LocalDate.of(2026, 10, 1))
            .validTo(LocalDate.of(2026, 10, 31))
            .status(RuleStatus.ACTIVE)
            .build();

        when(earningRuleRepository.findOneWithEagerRelationshipsById(2L)).thenReturn(Optional.of(existing));
        when(invoiceRuleHitRepository.existsByRuleId(2L)).thenReturn(true);

        assertThatThrownBy(() -> earningRuleService.deleteEarningRule(2L))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.HAS_HISTORY);
            });

        verify(earningRuleRepository, never()).delete(any(EarningRule.class));
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void deleteEarningRule_dataIntegrityViolationOnFlush_throwsHasHistory() {
        EarningRule existing = EarningRule.builder()
            .id(2L)
            .name("Concurrently Referenced Rule")
            .amountPerPoint(BigDecimal.valueOf(5000))
            .validFrom(LocalDate.of(2026, 10, 1))
            .validTo(LocalDate.of(2026, 10, 31))
            .status(RuleStatus.ACTIVE)
            .build();

        when(earningRuleRepository.findOneWithEagerRelationshipsById(2L)).thenReturn(Optional.of(existing));
        when(invoiceRuleHitRepository.existsByRuleId(2L)).thenReturn(false);
        doThrow(new DataIntegrityViolationException("fk_invoice_rule_hit_rule")).when(earningRuleRepository).flush();

        assertThatThrownBy(() -> earningRuleService.deleteEarningRule(2L))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.HAS_HISTORY);
            });

        verifyNoInteractions(auditLogRepository);
    }
}
