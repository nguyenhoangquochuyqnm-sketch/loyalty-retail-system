package vn.edu.uit.loyalty.service;

import jakarta.annotation.Nullable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.temporal.IsoFields;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.Ledger;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType;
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
import vn.edu.uit.loyalty.security.SecurityActorUtils;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.response.PointsReportResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PointsReportResponseDTO.PointsSeriesItemDTO;
import vn.edu.uit.loyalty.service.dto.response.PointsReportResponseDTO.PointsSummaryDTO;
import vn.edu.uit.loyalty.service.dto.response.ReportOptionsResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.ReportOptionsResponseDTO.StoreFilterOptionDTO;
import vn.edu.uit.loyalty.service.dto.response.ReportResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RevenueReportResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RevenueReportResponseDTO.RevenueByStoreItemDTO;
import vn.edu.uit.loyalty.service.dto.response.RevenueReportResponseDTO.RevenueSeriesItemDTO;
import vn.edu.uit.loyalty.service.dto.response.RevenueReportResponseDTO.RevenueSummaryDTO;
import vn.edu.uit.loyalty.service.dto.response.TiersReportResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.TiersReportResponseDTO.TierDistributionItemDTO;
import vn.edu.uit.loyalty.service.dto.response.TiersReportResponseDTO.TiersSummaryDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;

@Service
@Transactional(noRollbackFor = ResponseStatusException.class)
public class ReportService {

    private static final Logger LOG = LoggerFactory.getLogger(ReportService.class);

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String MAX_RANGE_DAYS_KEY = "report.maxRangeDays";
    private static final int DEFAULT_MAX_RANGE_DAYS = 365;
    private static final int RATE_SCALE = 2;
    private static final int PERCENTAGE_SCALE = 1;

    enum ReportType {
        REVENUE,
        POINTS,
        TIERS,
    }

    enum GroupBy {
        DAY,
        MONTH,
        QUARTER,
    }

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private LedgerRepository ledgerRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private TierHistoryRepository tierHistoryRepository;

    @Autowired
    private SystemConfigRepository systemConfigRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

    // ──────────────────────────────────────────────────────────────
    // REPORT OPTIONS (12.1)
    // ──────────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public ReportOptionsResponseDTO getReportOptions() {
        LOG.debug("Request to get Report options");

        if (isAdmin()) {
            List<String> reportTypes = Arrays.stream(ReportType.values()).map(Enum::name).toList();
            List<StoreFilterOptionDTO> storeFilter = storeRepository
                .findByStatusOrderByIdAsc(StoreStatus.ACTIVE)
                .stream()
                .map(StoreFilterOptionDTO::fromEntity)
                .toList();
            return new ReportOptionsResponseDTO(reportTypes, storeFilter);
        }

        Store store = this.resolveManagerStore();
        return new ReportOptionsResponseDTO(List.of(ReportType.REVENUE.name()), List.of(StoreFilterOptionDTO.fromEntity(store)));
    }

    // ──────────────────────────────────────────────────────────────
    // REPORT DATA (12.2)
    // ──────────────────────────────────────────────────────────────
    public ReportResponseDTO getReport(String type, LocalDate from, LocalDate to, String groupBy, @Nullable String storeIds) {
        LOG.debug("Request to get Report - type: {}, from: {}, to: {}, groupBy: {}, storeIds: {}", type, from, to, groupBy, storeIds);

        ReportType reportType = parseReportType(type);
        GroupBy grouping = parseGroupBy(groupBy);
        this.validateDateRange(from, to);

        Instant start = from.atStartOfDay(BUSINESS_ZONE).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();

        if (!isAdmin()) {
            Store managerStore = this.resolveManagerStore();
            if (reportType != ReportType.REVENUE) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.REPORT_NOT_ALLOWED);
            }
            this.enforceManagerScope(managerStore, parseStoreIds(storeIds));
            return this.generateRevenueReport(List.of(managerStore), List.of(), start, end, grouping);
        }

        return switch (reportType) {
            case REVENUE -> this.generateAdminRevenueReport(parseStoreIds(storeIds), start, end, grouping);
            case POINTS -> this.generatePointsReport(start, end, grouping);
            case TIERS -> this.generateTiersReport(start, end);
        };
    }

    // ──────────────────────────────────────────────────────────────
    // REVENUE
    // ──────────────────────────────────────────────────────────────
    private RevenueReportResponseDTO generateAdminRevenueReport(Set<Long> requestedStoreIds, Instant start, Instant end, GroupBy grouping) {
        if (requestedStoreIds.isEmpty()) {
            List<Store> activeStores = storeRepository.findByStatusOrderByIdAsc(StoreStatus.ACTIVE);
            return this.generateRevenueReport(activeStores, List.of(), start, end, grouping);
        }

        Map<Long, Store> foundStores = storeRepository
            .findAllById(requestedStoreIds)
            .stream()
            .collect(Collectors.toMap(Store::getId, Function.identity()));

        List<Store> scopedStores = new ArrayList<>();
        List<Long> excludedStores = new ArrayList<>();
        for (Long storeId : requestedStoreIds) {
            Store store = foundStores.get(storeId);
            if (store != null && store.getStatus() == StoreStatus.ACTIVE) {
                scopedStores.add(store);
            } else {
                excludedStores.add(storeId);
            }
        }

        return this.generateRevenueReport(scopedStores, excludedStores, start, end, grouping);
    }

    private RevenueReportResponseDTO generateRevenueReport(
        List<Store> scopedStores,
        List<Long> excludedStores,
        Instant start,
        Instant end,
        GroupBy grouping
    ) {
        boolean multiStore = scopedStores.size() > 1;

        List<Invoice> invoices = scopedStores.isEmpty()
            ? List.of()
            : invoiceRepository.findPaidInvoicesForReport(start, end, scopedStores.stream().map(Store::getId).toList());

        if (invoices.isEmpty()) {
            return new RevenueReportResponseDTO(
                true,
                new RevenueSummaryDTO(BigDecimal.ZERO, 0L, BigDecimal.ZERO),
                List.of(),
                multiStore ? List.of() : null,
                excludedStores
            );
        }

        BigDecimal totalRevenue = invoices.stream().map(Invoice::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        long totalInvoices = invoices.size();
        BigDecimal averageOrderValue = totalRevenue.divide(BigDecimal.valueOf(totalInvoices), 0, RoundingMode.HALF_UP);

        Map<LocalDate, BigDecimal> revenueByPeriod = new TreeMap<>();
        Map<LocalDate, Long> countByPeriod = new TreeMap<>();
        for (Invoice invoice : invoices) {
            LocalDate period = periodStart(invoice.getPaidAt().atZone(BUSINESS_ZONE).toLocalDate(), grouping);
            revenueByPeriod.merge(period, invoice.getTotal(), BigDecimal::add);
            countByPeriod.merge(period, 1L, Long::sum);
        }
        List<RevenueSeriesItemDTO> series = revenueByPeriod
            .entrySet()
            .stream()
            .map(entry ->
                new RevenueSeriesItemDTO(formatPeriod(entry.getKey(), grouping), entry.getValue(), countByPeriod.get(entry.getKey()))
            )
            .toList();

        List<RevenueByStoreItemDTO> byStore = multiStore ? buildRevenueByStore(scopedStores, invoices) : null;

        return new RevenueReportResponseDTO(
            false,
            new RevenueSummaryDTO(totalRevenue, totalInvoices, averageOrderValue),
            series,
            byStore,
            excludedStores
        );
    }

    private static List<RevenueByStoreItemDTO> buildRevenueByStore(List<Store> scopedStores, List<Invoice> invoices) {
        Map<Long, BigDecimal> revenueByStore = new LinkedHashMap<>();
        Map<Long, Long> countByStore = new LinkedHashMap<>();
        for (Invoice invoice : invoices) {
            Long storeId = invoice.getStore().getId();
            revenueByStore.merge(storeId, invoice.getTotal(), BigDecimal::add);
            countByStore.merge(storeId, 1L, Long::sum);
        }
        return scopedStores
            .stream()
            .map(store ->
                new RevenueByStoreItemDTO(
                    store.getId(),
                    store.getName(),
                    revenueByStore.getOrDefault(store.getId(), BigDecimal.ZERO),
                    countByStore.getOrDefault(store.getId(), 0L)
                )
            )
            .toList();
    }

    // ──────────────────────────────────────────────────────────────
    // POINTS
    // ──────────────────────────────────────────────────────────────
    private PointsReportResponseDTO generatePointsReport(Instant start, Instant end, GroupBy grouping) {
        List<Ledger> entries = ledgerRepository.findEarnAndRedeemForReport(start, end);

        if (entries.isEmpty()) {
            return new PointsReportResponseDTO(true, new PointsSummaryDTO(0L, 0L, 0.0), List.of());
        }

        Map<LocalDate, long[]> pointsByPeriod = new TreeMap<>();
        long totalEarned = 0L;
        long totalRedeemed = 0L;

        for (Ledger entry : entries) {
            LocalDate period = periodStart(entry.getCreatedAt().atZone(BUSINESS_ZONE).toLocalDate(), grouping);
            long points = Math.abs((long) entry.getPointsDelta());
            long[] bucket = pointsByPeriod.computeIfAbsent(period, k -> new long[2]);
            if (entry.getEntryType() == LedgerEntryType.EARN) {
                totalEarned += points;
                bucket[0] += points;
            } else if (entry.getEntryType() == LedgerEntryType.REDEEM) {
                totalRedeemed += points;
                bucket[1] += points;
            }
        }

        List<PointsSeriesItemDTO> series = pointsByPeriod
            .entrySet()
            .stream()
            .map(entry -> new PointsSeriesItemDTO(formatPeriod(entry.getKey(), grouping), entry.getValue()[0], entry.getValue()[1]))
            .toList();

        return new PointsReportResponseDTO(
            false,
            new PointsSummaryDTO(totalEarned, totalRedeemed, ratio(totalRedeemed, totalEarned, RATE_SCALE)),
            series
        );
    }

    // ──────────────────────────────────────────────────────────────
    // TIERS
    // ──────────────────────────────────────────────────────────────
    private TiersReportResponseDTO generateTiersReport(Instant start, Instant end) {
        List<TierMemberCountProjection> counts = memberRepository.countMembersGroupedByTier();
        long totalMembers = counts.stream().mapToLong(TierMemberCountProjection::getMemberCount).sum();

        if (totalMembers == 0) {
            return new TiersReportResponseDTO(true, new TiersSummaryDTO(0L, 0.0), List.of());
        }

        List<TierDistributionItemDTO> distribution = counts
            .stream()
            .map(row ->
                new TierDistributionItemDTO(
                    row.getTierName(),
                    row.getMemberCount(),
                    ratio(row.getMemberCount() * 100, totalMembers, PERCENTAGE_SCALE)
                )
            )
            .toList();

        long upgradedMembers = tierHistoryRepository.countDistinctUpgradedMembersBetween(start, end);

        return new TiersReportResponseDTO(
            false,
            new TiersSummaryDTO(totalMembers, ratio(upgradedMembers, totalMembers, RATE_SCALE)),
            distribution
        );
    }

    // ──────────────────────────────────────────────────────────────
    // VALIDATION & SCOPE HELPERS
    // ──────────────────────────────────────────────────────────────
    private static ReportType parseReportType(String type) {
        try {
            return ReportType.valueOf(type.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_REPORT_TYPE);
        }
    }

    private static GroupBy parseGroupBy(String groupBy) {
        try {
            return GroupBy.valueOf(groupBy.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
        }
    }

    private void validateDateRange(LocalDate from, LocalDate to) {
        if (from.isAfter(to) || ChronoUnit.DAYS.between(from, to) > this.getMaxRangeDays()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_DATE_RANGE);
        }
    }

    int getMaxRangeDays() {
        return systemConfigRepository
            .findByConfigKeyIgnoreCase(MAX_RANGE_DAYS_KEY)
            .map(config -> {
                try {
                    return Integer.parseInt(config.getConfigValue().trim());
                } catch (NumberFormatException e) {
                    LOG.warn(
                        "Invalid {} config value: '{}', using default {}",
                        MAX_RANGE_DAYS_KEY,
                        config.getConfigValue(),
                        DEFAULT_MAX_RANGE_DAYS
                    );
                    return DEFAULT_MAX_RANGE_DAYS;
                }
            })
            .filter(days -> days > 0)
            .orElse(DEFAULT_MAX_RANGE_DAYS);
    }

    private static Set<Long> parseStoreIds(@Nullable String storeIds) {
        Set<Long> parsed = new LinkedHashSet<>();
        if (storeIds == null || storeIds.isBlank()) {
            return parsed;
        }
        for (String token : storeIds.split(",")) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            try {
                parsed.add(Long.parseLong(trimmed));
            } catch (NumberFormatException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
            }
        }
        return parsed;
    }

    private void enforceManagerScope(Store managerStore, Set<Long> requestedStoreIds) {
        List<Long> foreignStoreIds = requestedStoreIds
            .stream()
            .filter(id -> !id.equals(managerStore.getId()))
            .toList();
        if (foreignStoreIds.isEmpty()) {
            return;
        }

        auditLogRepository.saveAndFlush(
            AuditLog.builder()
                .action(ErrorConstants.SCOPE_VIOLATION)
                .entityType("STORE")
                .entityId(foreignStoreIds.getFirst())
                .reason("Store manager attempted to access revenue report of store(s) " + foreignStoreIds)
                .createdAt(Instant.now())
                .actor(SecurityActorUtils.resolveCurrentActor(userAccountRepository))
                .build()
        );
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.SCOPE_VIOLATION);
    }

    private Store resolveManagerStore() {
        Store store = SecurityUtils.getCurrentUserStoreId()
            .flatMap(storeRepository::findById)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.NO_STORE_ASSIGNED));
        if (store.getStatus() != StoreStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.STORE_INACTIVE);
        }
        return store;
    }

    private static boolean isAdmin() {
        return SecurityUtils.hasCurrentUserAnyOfAuthorities(AuthoritiesConstants.ADMIN);
    }

    // ──────────────────────────────────────────────────────────────
    // PERIOD & MATH HELPERS
    // ──────────────────────────────────────────────────────────────
    static LocalDate periodStart(LocalDate date, GroupBy grouping) {
        return switch (grouping) {
            case DAY -> date;
            case MONTH -> date.withDayOfMonth(1);
            case QUARTER -> date.withMonth(((date.getMonthValue() - 1) / 3) * 3 + 1).withDayOfMonth(1);
        };
    }

    static String formatPeriod(LocalDate periodStart, GroupBy grouping) {
        return switch (grouping) {
            case DAY -> periodStart.toString();
            case MONTH -> "%d-%02d".formatted(periodStart.getYear(), periodStart.getMonthValue());
            case QUARTER -> "%d-Q%d".formatted(periodStart.getYear(), periodStart.get(IsoFields.QUARTER_OF_YEAR));
        };
    }

    private static double ratio(long numerator, long denominator, int scale) {
        if (denominator == 0) {
            return 0.0;
        }
        return BigDecimal.valueOf(numerator).divide(BigDecimal.valueOf(denominator), scale, RoundingMode.HALF_UP).doubleValue();
    }
}
