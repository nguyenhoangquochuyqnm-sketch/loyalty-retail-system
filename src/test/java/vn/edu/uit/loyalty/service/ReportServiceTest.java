package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.Ledger;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.SystemConfig;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.InvoiceRepository;
import vn.edu.uit.loyalty.repository.LedgerRepository;
import vn.edu.uit.loyalty.repository.MemberRepository;
import vn.edu.uit.loyalty.repository.MemberRepository.TierMemberCountProjection;
import vn.edu.uit.loyalty.repository.StoreRepository;
import vn.edu.uit.loyalty.repository.SystemConfigRepository;
import vn.edu.uit.loyalty.repository.TierHistoryRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.response.PointsReportResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PointsReportResponseDTO.PointsSeriesItemDTO;
import vn.edu.uit.loyalty.service.dto.response.ReportOptionsResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.ReportOptionsResponseDTO.StoreFilterOptionDTO;
import vn.edu.uit.loyalty.service.dto.response.ReportResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RevenueReportResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RevenueReportResponseDTO.RevenueByStoreItemDTO;
import vn.edu.uit.loyalty.service.dto.response.RevenueReportResponseDTO.RevenueSeriesItemDTO;
import vn.edu.uit.loyalty.service.dto.response.TiersReportResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.TiersReportResponseDTO.TierDistributionItemDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Mock
    private StoreRepository storeRepository;

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private LedgerRepository ledgerRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private TierHistoryRepository tierHistoryRepository;

    @Mock
    private SystemConfigRepository systemConfigRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private UserAccountRepository userAccountRepository;

    @InjectMocks
    private ReportService reportService;

    private MockedStatic<SecurityUtils> mockedSecurity;

    @BeforeEach
    void setUp() {
        mockedSecurity = mockStatic(SecurityUtils.class);
    }

    @AfterEach
    void tearDown() {
        mockedSecurity.close();
    }

    // ──────────────────────────────────────────────────────────────
    // getReportOptions()
    // ──────────────────────────────────────────────────────────────

    @Test
    void getReportOptions_Admin_ReturnsAllTypesAndActiveStores() {
        mockAdmin();
        Store store1 = store(1L, "Store ABC", StoreStatus.ACTIVE);
        Store store2 = store(2L, "Store XYZ", StoreStatus.ACTIVE);
        when(storeRepository.findByStatusOrderByIdAsc(StoreStatus.ACTIVE)).thenReturn(List.of(store1, store2));

        ReportOptionsResponseDTO result = reportService.getReportOptions();

        assertThat(result.reportTypes()).containsExactly("REVENUE", "POINTS", "TIERS");
        assertThat(result.storeFilter()).containsExactly(
            new StoreFilterOptionDTO(1L, "Store ABC"),
            new StoreFilterOptionDTO(2L, "Store XYZ")
        );
    }

    @Test
    void getReportOptions_StoreManager_ReturnsRevenueAndOwnStore() {
        Store store = store(1L, "Store ABC", StoreStatus.ACTIVE);
        mockStoreManager(1L);
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));

        ReportOptionsResponseDTO result = reportService.getReportOptions();

        assertThat(result.reportTypes()).containsExactly("REVENUE");
        assertThat(result.storeFilter()).containsExactly(new StoreFilterOptionDTO(1L, "Store ABC"));
    }

    @Test
    void getReportOptions_StoreManagerWithoutStoreClaim_ThrowsNoStoreAssigned() {
        mockStoreManager(null);

        assertThatThrownBy(() -> reportService.getReportOptions())
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.NO_STORE_ASSIGNED);
            });
    }

    @Test
    void getReportOptions_StoreManagerStoreNotFound_ThrowsNoStoreAssigned() {
        mockStoreManager(99L);
        when(storeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reportService.getReportOptions())
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.NO_STORE_ASSIGNED);
            });
    }

    @Test
    void getReportOptions_StoreManagerInactiveStore_ThrowsStoreInactive() {
        mockStoreManager(1L);
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store(1L, "Store ABC", StoreStatus.INACTIVE)));

        assertThatThrownBy(() -> reportService.getReportOptions())
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.STORE_INACTIVE);
            });
    }

    // ──────────────────────────────────────────────────────────────
    // Validation
    // ──────────────────────────────────────────────────────────────

    @Test
    void getReport_InvalidReportType_ThrowsBadRequest() {
        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);

        assertThatThrownBy(() -> reportService.getReport("UNKNOWN", from, to, "DAY", null))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVALID_REPORT_TYPE);
            });

        verifyNoInteractions(invoiceRepository, ledgerRepository, memberRepository);
    }

    @Test
    void getReport_InvalidGroupBy_ThrowsValidationError() {
        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);

        assertThatThrownBy(() -> reportService.getReport("REVENUE", from, to, "YEAR", null))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
            });
    }

    @Test
    void getReport_FromAfterTo_ThrowsInvalidDateRange() {
        LocalDate from = LocalDate.of(2026, 10, 31);
        LocalDate to = LocalDate.of(2026, 10, 1);

        assertThatThrownBy(() -> reportService.getReport("REVENUE", from, to, "DAY", null))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVALID_DATE_RANGE);
            });
    }

    @Test
    void getReport_RangeExceedsConfiguredMaxDays_ThrowsInvalidDateRange() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 2, 15);
        when(systemConfigRepository.findByConfigKeyIgnoreCase("report.maxRangeDays")).thenReturn(
            Optional.of(SystemConfig.builder().configKey("report.maxRangeDays").configValue("30").build())
        );

        assertThatThrownBy(() -> reportService.getReport("REVENUE", from, to, "DAY", null))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVALID_DATE_RANGE);
            });
    }

    @Test
    void getMaxRangeDays_InvalidOrMissingConfig_UsesDefault365() {
        when(systemConfigRepository.findByConfigKeyIgnoreCase("report.maxRangeDays")).thenReturn(Optional.empty());
        assertThat(reportService.getMaxRangeDays()).isEqualTo(365);

        when(systemConfigRepository.findByConfigKeyIgnoreCase("report.maxRangeDays")).thenReturn(
            Optional.of(SystemConfig.builder().configValue("not-a-number").build())
        );
        assertThat(reportService.getMaxRangeDays()).isEqualTo(365);

        when(systemConfigRepository.findByConfigKeyIgnoreCase("report.maxRangeDays")).thenReturn(
            Optional.of(SystemConfig.builder().configValue("0").build())
        );
        assertThat(reportService.getMaxRangeDays()).isEqualTo(365);
    }

    @Test
    void getReport_NonNumericStoreIds_ThrowsValidationError() {
        mockAdmin();
        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);
        when(systemConfigRepository.findByConfigKeyIgnoreCase("report.maxRangeDays")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reportService.getReport("REVENUE", from, to, "DAY", "1,abc"))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
            });
    }

    // ──────────────────────────────────────────────────────────────
    // Store Manager Scope Enforcement
    // ──────────────────────────────────────────────────────────────

    @Test
    void getReport_StoreManagerRequestingPoints_ThrowsReportNotAllowed() {
        mockStoreManager(1L);
        when(systemConfigRepository.findByConfigKeyIgnoreCase("report.maxRangeDays")).thenReturn(Optional.empty());
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store(1L, "Store ABC", StoreStatus.ACTIVE)));

        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);

        assertThatThrownBy(() -> reportService.getReport("POINTS", from, to, "DAY", null))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.REPORT_NOT_ALLOWED);
            });

        verifyNoInteractions(ledgerRepository, auditLogRepository);
    }

    @Test
    void getReport_StoreManagerRequestingTiers_ThrowsReportNotAllowed() {
        mockStoreManager(1L);
        when(systemConfigRepository.findByConfigKeyIgnoreCase("report.maxRangeDays")).thenReturn(Optional.empty());
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store(1L, "Store ABC", StoreStatus.ACTIVE)));

        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);

        assertThatThrownBy(() -> reportService.getReport("TIERS", from, to, "DAY", null))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.REPORT_NOT_ALLOWED);
            });
    }

    @Test
    void getReport_StoreManagerSupplyingForeignStore_LogsAuditAndThrowsScopeViolation() {
        Store ownStore = store(1L, "Store ABC", StoreStatus.ACTIVE);
        UserAccount manager = UserAccount.builder().id(10L).role(Role.STORE_MANAGER).name("Manager A").build();
        mockStoreManager(1L);
        mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(10L));
        when(systemConfigRepository.findByConfigKeyIgnoreCase("report.maxRangeDays")).thenReturn(Optional.empty());
        when(storeRepository.findById(1L)).thenReturn(Optional.of(ownStore));
        when(userAccountRepository.findById(10L)).thenReturn(Optional.of(manager));

        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);

        assertThatThrownBy(() -> reportService.getReport("REVENUE", from, to, "DAY", "1,2"))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.SCOPE_VIOLATION);
            });

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).saveAndFlush(captor.capture());
        AuditLog log = captor.getValue();
        assertThat(log.getAction()).isEqualTo(ErrorConstants.SCOPE_VIOLATION);
        assertThat(log.getEntityType()).isEqualTo("STORE");
        assertThat(log.getEntityId()).isEqualTo(2L);
        assertThat(log.getActor()).isEqualTo(manager);
        verifyNoInteractions(invoiceRepository);
    }

    @Test
    void getReport_StoreManagerOwnStore_OmitsByStore() {
        Store ownStore = store(1L, "Store ABC", StoreStatus.ACTIVE);
        mockStoreManager(1L);
        when(systemConfigRepository.findByConfigKeyIgnoreCase("report.maxRangeDays")).thenReturn(Optional.empty());
        when(storeRepository.findById(1L)).thenReturn(Optional.of(ownStore));

        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);
        Instant start = from.atStartOfDay(BUSINESS_ZONE).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();

        Invoice inv1 = paidInvoice(ownStore, BigDecimal.valueOf(200000), instantAt(2026, 10, 1, 10));
        Invoice inv2 = paidInvoice(ownStore, BigDecimal.valueOf(300000), instantAt(2026, 10, 1, 15));
        when(invoiceRepository.findPaidInvoicesForReport(start, end, List.of(1L))).thenReturn(List.of(inv1, inv2));

        ReportResponseDTO raw = reportService.getReport("revenue", from, to, "day", "1");

        assertThat(raw).isInstanceOf(RevenueReportResponseDTO.class);
        RevenueReportResponseDTO result = (RevenueReportResponseDTO) raw;
        assertThat(result.empty()).isFalse();
        assertThat(result.summary().totalRevenue()).isEqualByComparingTo(BigDecimal.valueOf(500000));
        assertThat(result.summary().totalInvoices()).isEqualTo(2L);
        assertThat(result.summary().averageOrderValue()).isEqualByComparingTo(BigDecimal.valueOf(250000));
        assertThat(result.series()).containsExactly(new RevenueSeriesItemDTO("2026-10-01", BigDecimal.valueOf(500000), 2L));
        assertThat(result.byStore()).isNull();
        assertThat(result.excludedStores()).isEmpty();
        verify(auditLogRepository, never()).saveAndFlush(any());
    }

    // ──────────────────────────────────────────────────────────────
    // Revenue Report (Admin)
    // ──────────────────────────────────────────────────────────────

    @Test
    void getReport_AdminRevenueMultiStore_IncludesByStoreAndMonthGrouping() {
        mockAdmin();
        when(systemConfigRepository.findByConfigKeyIgnoreCase("report.maxRangeDays")).thenReturn(Optional.empty());

        Store store1 = store(1L, "Store ABC", StoreStatus.ACTIVE);
        Store store2 = store(2L, "Store XYZ", StoreStatus.ACTIVE);
        when(storeRepository.findByStatusOrderByIdAsc(StoreStatus.ACTIVE)).thenReturn(List.of(store1, store2));

        LocalDate from = LocalDate.of(2026, 9, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);
        Instant start = from.atStartOfDay(BUSINESS_ZONE).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();

        Invoice inv1 = paidInvoice(store1, BigDecimal.valueOf(300000), instantAt(2026, 9, 15, 9));
        Invoice inv2 = paidInvoice(store1, BigDecimal.valueOf(200000), instantAt(2026, 10, 5, 11));
        Invoice inv3 = paidInvoice(store2, BigDecimal.valueOf(400000), instantAt(2026, 10, 20, 14));
        when(invoiceRepository.findPaidInvoicesForReport(start, end, List.of(1L, 2L))).thenReturn(List.of(inv1, inv2, inv3));

        RevenueReportResponseDTO result = (RevenueReportResponseDTO) reportService.getReport("REVENUE", from, to, "MONTH", null);

        assertThat(result.empty()).isFalse();
        assertThat(result.summary().totalRevenue()).isEqualByComparingTo(BigDecimal.valueOf(900000));
        assertThat(result.summary().totalInvoices()).isEqualTo(3L);
        assertThat(result.summary().averageOrderValue()).isEqualByComparingTo(BigDecimal.valueOf(300000));
        assertThat(result.series()).containsExactly(
            new RevenueSeriesItemDTO("2026-09", BigDecimal.valueOf(300000), 1L),
            new RevenueSeriesItemDTO("2026-10", BigDecimal.valueOf(600000), 2L)
        );
        assertThat(result.byStore()).containsExactly(
            new RevenueByStoreItemDTO(1L, "Store ABC", BigDecimal.valueOf(500000), 2L),
            new RevenueByStoreItemDTO(2L, "Store XYZ", BigDecimal.valueOf(400000), 1L)
        );
        assertThat(result.excludedStores()).isEmpty();
    }

    @Test
    void getReport_AdminRevenueQuarterGroupingAndExcludedStores() {
        mockAdmin();
        when(systemConfigRepository.findByConfigKeyIgnoreCase("report.maxRangeDays")).thenReturn(Optional.empty());

        Store active1 = store(1L, "Store ABC", StoreStatus.ACTIVE);
        Store inactive2 = store(2L, "Store Closed", StoreStatus.INACTIVE);
        when(storeRepository.findAllById(any())).thenReturn(List.of(active1, inactive2));

        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 6, 30);
        Instant start = from.atStartOfDay(BUSINESS_ZONE).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();

        Invoice inv1 = paidInvoice(active1, BigDecimal.valueOf(100000), instantAt(2026, 2, 10, 10));
        Invoice inv2 = paidInvoice(active1, BigDecimal.valueOf(250000), instantAt(2026, 5, 1, 12));
        when(invoiceRepository.findPaidInvoicesForReport(start, end, List.of(1L))).thenReturn(List.of(inv1, inv2));

        RevenueReportResponseDTO result = (RevenueReportResponseDTO) reportService.getReport("REVENUE", from, to, "QUARTER", "1,2,99");

        assertThat(result.empty()).isFalse();
        assertThat(result.byStore()).isNull();
        assertThat(result.excludedStores()).containsExactly(2L, 99L);
        assertThat(result.series()).containsExactly(
            new RevenueSeriesItemDTO("2026-Q1", BigDecimal.valueOf(100000), 1L),
            new RevenueSeriesItemDTO("2026-Q2", BigDecimal.valueOf(250000), 1L)
        );
    }

    @Test
    void getReport_AdminRevenueOnlyExcludedStores_ReturnsEmptyWithoutQueryingInvoices() {
        mockAdmin();
        when(systemConfigRepository.findByConfigKeyIgnoreCase("report.maxRangeDays")).thenReturn(Optional.empty());
        when(storeRepository.findAllById(any())).thenReturn(List.of(store(2L, "Closed", StoreStatus.INACTIVE)));

        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);

        RevenueReportResponseDTO result = (RevenueReportResponseDTO) reportService.getReport("REVENUE", from, to, "DAY", "2,99");

        assertThat(result.empty()).isTrue();
        assertThat(result.summary().totalRevenue()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.summary().totalInvoices()).isZero();
        assertThat(result.summary().averageOrderValue()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.series()).isEmpty();
        assertThat(result.byStore()).isNull();
        assertThat(result.excludedStores()).containsExactly(2L, 99L);
        verifyNoInteractions(invoiceRepository);
    }

    @Test
    void getReport_AdminRevenueMultiStoreNoInvoices_ReturnsEmptyWithEmptyByStoreList() {
        mockAdmin();
        when(systemConfigRepository.findByConfigKeyIgnoreCase("report.maxRangeDays")).thenReturn(Optional.empty());
        Store store1 = store(1L, "Store ABC", StoreStatus.ACTIVE);
        Store store2 = store(2L, "Store XYZ", StoreStatus.ACTIVE);
        when(storeRepository.findByStatusOrderByIdAsc(StoreStatus.ACTIVE)).thenReturn(List.of(store1, store2));

        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);
        Instant start = from.atStartOfDay(BUSINESS_ZONE).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();
        when(invoiceRepository.findPaidInvoicesForReport(start, end, List.of(1L, 2L))).thenReturn(List.of());

        RevenueReportResponseDTO result = (RevenueReportResponseDTO) reportService.getReport("REVENUE", from, to, "DAY", null);

        assertThat(result.empty()).isTrue();
        assertThat(result.series()).isEmpty();
        assertThat(result.byStore()).isEmpty();
    }

    // ──────────────────────────────────────────────────────────────
    // Points Report (Admin)
    // ──────────────────────────────────────────────────────────────

    @Test
    void getReport_AdminPoints_AggregatesEarnAndRedeemWithRedemptionRate() {
        mockAdmin();
        when(systemConfigRepository.findByConfigKeyIgnoreCase("report.maxRangeDays")).thenReturn(Optional.empty());

        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 3);
        Instant start = from.atStartOfDay(BUSINESS_ZONE).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();

        Ledger earn1 = ledger(LedgerEntryType.EARN, 200, instantAt(2026, 10, 1, 9));
        Ledger redeem1 = ledger(LedgerEntryType.REDEEM, -50, instantAt(2026, 10, 1, 15));
        Ledger earn2 = ledger(LedgerEntryType.EARN, 50, instantAt(2026, 10, 2, 11));
        Ledger redeem2 = ledger(LedgerEntryType.REDEEM, -30, instantAt(2026, 10, 3, 18));

        when(ledgerRepository.findEarnAndRedeemForReport(start, end)).thenReturn(List.of(earn1, redeem1, earn2, redeem2));

        PointsReportResponseDTO result = (PointsReportResponseDTO) reportService.getReport("POINTS", from, to, "DAY", null);

        assertThat(result.empty()).isFalse();
        assertThat(result.summary().totalEarned()).isEqualTo(250L);
        assertThat(result.summary().totalRedeemed()).isEqualTo(80L);
        assertThat(result.summary().redemptionRate()).isEqualTo(0.32);
        assertThat(result.series()).containsExactly(
            new PointsSeriesItemDTO("2026-10-01", 200L, 50L),
            new PointsSeriesItemDTO("2026-10-02", 50L, 0L),
            new PointsSeriesItemDTO("2026-10-03", 0L, 30L)
        );
    }

    @Test
    void getReport_AdminPointsNoEntries_ReturnsEmptyShape() {
        mockAdmin();
        when(systemConfigRepository.findByConfigKeyIgnoreCase("report.maxRangeDays")).thenReturn(Optional.empty());

        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);
        Instant start = from.atStartOfDay(BUSINESS_ZONE).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();
        when(ledgerRepository.findEarnAndRedeemForReport(start, end)).thenReturn(List.of());

        PointsReportResponseDTO result = (PointsReportResponseDTO) reportService.getReport("POINTS", from, to, "DAY", null);

        assertThat(result.empty()).isTrue();
        assertThat(result.summary().totalEarned()).isZero();
        assertThat(result.summary().totalRedeemed()).isZero();
        assertThat(result.summary().redemptionRate()).isZero();
        assertThat(result.series()).isEmpty();
    }

    // ──────────────────────────────────────────────────────────────
    // Tiers Report (Admin)
    // ──────────────────────────────────────────────────────────────

    @Test
    void getReport_AdminTiers_ComputesDistributionPercentagesAndUpgradeRate() {
        mockAdmin();
        when(systemConfigRepository.findByConfigKeyIgnoreCase("report.maxRangeDays")).thenReturn(Optional.empty());

        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);
        Instant start = from.atStartOfDay(BUSINESS_ZONE).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();

        when(memberRepository.countMembersGroupedByTier()).thenReturn(
            List.of(tierProjection(1L, "Silver", 1, 1250L), tierProjection(2L, "Gold", 2, 340L), tierProjection(3L, "Diamond", 3, 45L))
        );
        when(tierHistoryRepository.countDistinctUpgradedMembersBetween(start, end)).thenReturn(245L);

        TiersReportResponseDTO result = (TiersReportResponseDTO) reportService.getReport("TIERS", from, to, "DAY", null);

        assertThat(result.empty()).isFalse();
        assertThat(result.summary().totalMembers()).isEqualTo(1635L);
        assertThat(result.summary().upgradeRate()).isEqualTo(0.15);
        assertThat(result.distribution()).containsExactly(
            new TierDistributionItemDTO("Silver", 1250L, 76.5),
            new TierDistributionItemDTO("Gold", 340L, 20.8),
            new TierDistributionItemDTO("Diamond", 45L, 2.8)
        );
    }

    @Test
    void getReport_AdminTiersNoMembers_ReturnsEmptyShape() {
        mockAdmin();
        when(systemConfigRepository.findByConfigKeyIgnoreCase("report.maxRangeDays")).thenReturn(Optional.empty());
        when(memberRepository.countMembersGroupedByTier()).thenReturn(List.of(tierProjection(1L, "Silver", 1, 0L)));

        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);

        TiersReportResponseDTO result = (TiersReportResponseDTO) reportService.getReport("TIERS", from, to, "DAY", null);

        assertThat(result.empty()).isTrue();
        assertThat(result.summary().totalMembers()).isZero();
        assertThat(result.summary().upgradeRate()).isZero();
        assertThat(result.distribution()).isEmpty();
        verifyNoInteractions(tierHistoryRepository);
    }

    // ──────────────────────────────────────────────────────────────
    // Helpers
    // ──────────────────────────────────────────────────────────────

    private void mockAdmin() {
        mockedSecurity.when(() -> SecurityUtils.hasCurrentUserAnyOfAuthorities(AuthoritiesConstants.ADMIN)).thenReturn(true);
    }

    private void mockStoreManager(Long storeId) {
        mockedSecurity.when(() -> SecurityUtils.hasCurrentUserAnyOfAuthorities(AuthoritiesConstants.ADMIN)).thenReturn(false);
        mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.ofNullable(storeId));
    }

    private static Store store(Long id, String name, StoreStatus status) {
        return Store.builder().id(id).name(name).status(status).createdAt(Instant.now()).build();
    }

    private static Invoice paidInvoice(Store store, BigDecimal total, Instant paidAt) {
        return Invoice.builder().store(store).total(total).paidAt(paidAt).build();
    }

    private static Ledger ledger(LedgerEntryType entryType, int pointsDelta, Instant createdAt) {
        return Ledger.builder().entryType(entryType).pointsDelta(pointsDelta).createdAt(createdAt).build();
    }

    private static Instant instantAt(int year, int month, int day, int hour) {
        return LocalDate.of(year, month, day).atTime(hour, 0).atZone(BUSINESS_ZONE).toInstant();
    }

    private static TierMemberCountProjection tierProjection(Long tierId, String tierName, Integer rankOrder, Long memberCount) {
        return new TierMemberCountProjection() {
            @Override
            public Long getTierId() {
                return tierId;
            }

            @Override
            public String getTierName() {
                return tierName;
            }

            @Override
            public Integer getRankOrder() {
                return rankOrder;
            }

            @Override
            public Long getMemberCount() {
                return memberCount;
            }
        };
    }
}
