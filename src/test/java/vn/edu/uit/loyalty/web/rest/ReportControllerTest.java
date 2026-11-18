package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.ReportService;
import vn.edu.uit.loyalty.service.dto.response.PointsReportResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PointsReportResponseDTO.PointsSeriesItemDTO;
import vn.edu.uit.loyalty.service.dto.response.PointsReportResponseDTO.PointsSummaryDTO;
import vn.edu.uit.loyalty.service.dto.response.ReportOptionsResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.ReportOptionsResponseDTO.StoreFilterOptionDTO;
import vn.edu.uit.loyalty.service.dto.response.RevenueReportResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RevenueReportResponseDTO.RevenueByStoreItemDTO;
import vn.edu.uit.loyalty.service.dto.response.RevenueReportResponseDTO.RevenueSeriesItemDTO;
import vn.edu.uit.loyalty.service.dto.response.RevenueReportResponseDTO.RevenueSummaryDTO;
import vn.edu.uit.loyalty.service.dto.response.TiersReportResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.TiersReportResponseDTO.TierDistributionItemDTO;
import vn.edu.uit.loyalty.service.dto.response.TiersReportResponseDTO.TiersSummaryDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;

@ExtendWith(MockitoExtension.class)
class ReportControllerTest {

    @Mock
    private ReportService reportService;

    @InjectMocks
    private ReportController reportController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(reportController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
    }

    @Test
    void classHasStoreManagerOrAdminPreAuthorizeAnnotation() {
        PreAuthorize annotation = ReportController.class.getAnnotation(PreAuthorize.class);
        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEqualTo(
            "hasAnyAuthority(\"" + AuthoritiesConstants.STORE_MANAGER + "\", \"" + AuthoritiesConstants.ADMIN + "\")"
        );
    }

    @Test
    void getReportOptions_OnV1Endpoint_ReturnsOptions() throws Exception {
        ReportOptionsResponseDTO response = new ReportOptionsResponseDTO(
            List.of("REVENUE", "POINTS", "TIERS"),
            List.of(new StoreFilterOptionDTO(1L, "Store ABC"), new StoreFilterOptionDTO(2L, "Store XYZ"))
        );
        when(reportService.getReportOptions()).thenReturn(response);

        mockMvc
            .perform(get("/api/v1/reports/options"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.reportTypes[0]").value("REVENUE"))
            .andExpect(jsonPath("$.reportTypes[1]").value("POINTS"))
            .andExpect(jsonPath("$.reportTypes[2]").value("TIERS"))
            .andExpect(jsonPath("$.storeFilter[0].id").value(1))
            .andExpect(jsonPath("$.storeFilter[0].name").value("Store ABC"))
            .andExpect(jsonPath("$.storeFilter[1].id").value(2))
            .andExpect(jsonPath("$.storeFilter[1].name").value("Store XYZ"));

        verify(reportService).getReportOptions();
    }

    @Test
    void getReportOptions_OnAliasEndpoint_ReturnsOptions() throws Exception {
        ReportOptionsResponseDTO response = new ReportOptionsResponseDTO(
            List.of("REVENUE"),
            List.of(new StoreFilterOptionDTO(1L, "Store ABC"))
        );
        when(reportService.getReportOptions()).thenReturn(response);

        mockMvc
            .perform(get("/api/reports/options"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.reportTypes[0]").value("REVENUE"))
            .andExpect(jsonPath("$.storeFilter[0].id").value(1));

        verify(reportService).getReportOptions();
    }

    @Test
    void getReportOptions_NoStoreAssigned_Returns400() throws Exception {
        when(reportService.getReportOptions()).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.NO_STORE_ASSIGNED)
        );

        mockMvc
            .perform(get("/api/v1/reports/options"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.NO_STORE_ASSIGNED));
    }

    @Test
    void getReport_RevenueMultiStore_ReturnsSummarySeriesAndByStore() throws Exception {
        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);
        RevenueReportResponseDTO response = new RevenueReportResponseDTO(
            false,
            new RevenueSummaryDTO(BigDecimal.valueOf(500000000L), 1500L, BigDecimal.valueOf(333333L)),
            List.of(new RevenueSeriesItemDTO("2026-10-01", BigDecimal.valueOf(15000000L), 45L)),
            List.of(new RevenueByStoreItemDTO(1L, "Store ABC", BigDecimal.valueOf(300000000L), 900L)),
            List.of(99L)
        );
        when(reportService.getReport("REVENUE", from, to, "DAY", null)).thenReturn(response);

        mockMvc
            .perform(get("/api/v1/reports/REVENUE").param("from", "2026-10-01").param("to", "2026-10-31"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.empty").value(false))
            .andExpect(jsonPath("$.summary.totalRevenue").value(500000000))
            .andExpect(jsonPath("$.summary.totalInvoices").value(1500))
            .andExpect(jsonPath("$.summary.averageOrderValue").value(333333))
            .andExpect(jsonPath("$.series[0].period").value("2026-10-01"))
            .andExpect(jsonPath("$.series[0].revenue").value(15000000))
            .andExpect(jsonPath("$.series[0].invoiceCount").value(45))
            .andExpect(jsonPath("$.byStore[0].storeId").value(1))
            .andExpect(jsonPath("$.byStore[0].storeName").value("Store ABC"))
            .andExpect(jsonPath("$.byStore[0].revenue").value(300000000))
            .andExpect(jsonPath("$.byStore[0].invoiceCount").value(900))
            .andExpect(jsonPath("$.excludedStores[0]").value(99));

        verify(reportService).getReport("REVENUE", from, to, "DAY", null);
    }

    @Test
    void getReport_RevenueSingleStoreOnAliasEndpoint_OmitsNullByStore() throws Exception {
        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);
        RevenueReportResponseDTO response = new RevenueReportResponseDTO(
            true,
            new RevenueSummaryDTO(BigDecimal.ZERO, 0L, BigDecimal.ZERO),
            List.of(),
            null,
            List.of()
        );
        when(reportService.getReport("REVENUE", from, to, "MONTH", "1")).thenReturn(response);

        mockMvc
            .perform(
                get("/api/reports/REVENUE")
                    .param("from", "2026-10-01")
                    .param("to", "2026-10-31")
                    .param("groupBy", "MONTH")
                    .param("storeIds", "1")
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.empty").value(true))
            .andExpect(jsonPath("$.byStore").doesNotExist())
            .andExpect(jsonPath("$.series").isEmpty())
            .andExpect(jsonPath("$.excludedStores").isEmpty());

        verify(reportService).getReport("REVENUE", from, to, "MONTH", "1");
    }

    @Test
    void getReport_Points_ReturnsPointsReport() throws Exception {
        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);
        PointsReportResponseDTO response = new PointsReportResponseDTO(
            false,
            new PointsSummaryDTO(250000L, 80000L, 0.32),
            List.of(new PointsSeriesItemDTO("2026-10-01", 8500L, 2100L))
        );
        when(reportService.getReport("POINTS", from, to, "DAY", null)).thenReturn(response);

        mockMvc
            .perform(get("/api/v1/reports/POINTS").param("from", "2026-10-01").param("to", "2026-10-31"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.empty").value(false))
            .andExpect(jsonPath("$.summary.totalEarned").value(250000))
            .andExpect(jsonPath("$.summary.totalRedeemed").value(80000))
            .andExpect(jsonPath("$.summary.redemptionRate").value(0.32))
            .andExpect(jsonPath("$.series[0].period").value("2026-10-01"))
            .andExpect(jsonPath("$.series[0].earned").value(8500))
            .andExpect(jsonPath("$.series[0].redeemed").value(2100));

        verify(reportService).getReport("POINTS", from, to, "DAY", null);
    }

    @Test
    void getReport_Tiers_ReturnsTiersReport() throws Exception {
        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);
        TiersReportResponseDTO response = new TiersReportResponseDTO(
            false,
            new TiersSummaryDTO(1635L, 0.15),
            List.of(
                new TierDistributionItemDTO("Silver", 1250L, 76.5),
                new TierDistributionItemDTO("Gold", 340L, 20.8),
                new TierDistributionItemDTO("Diamond", 45L, 2.7)
            )
        );
        when(reportService.getReport("TIERS", from, to, "DAY", null)).thenReturn(response);

        mockMvc
            .perform(get("/api/v1/reports/TIERS").param("from", "2026-10-01").param("to", "2026-10-31"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.empty").value(false))
            .andExpect(jsonPath("$.summary.totalMembers").value(1635))
            .andExpect(jsonPath("$.summary.upgradeRate").value(0.15))
            .andExpect(jsonPath("$.distribution[0].tier").value("Silver"))
            .andExpect(jsonPath("$.distribution[0].count").value(1250))
            .andExpect(jsonPath("$.distribution[0].percentage").value(76.5));

        verify(reportService).getReport("TIERS", from, to, "DAY", null);
    }

    @Test
    void getReport_MissingRequiredDateParam_Returns400() throws Exception {
        mockMvc
            .perform(get("/api/v1/reports/REVENUE").param("from", "2026-10-01"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));

        verifyNoInteractions(reportService);
    }

    @Test
    void getReport_InvalidDateRange_Returns400() throws Exception {
        LocalDate from = LocalDate.of(2026, 10, 31);
        LocalDate to = LocalDate.of(2026, 10, 1);
        when(reportService.getReport("REVENUE", from, to, "DAY", null)).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_DATE_RANGE)
        );

        mockMvc
            .perform(get("/api/v1/reports/REVENUE").param("from", "2026-10-31").param("to", "2026-10-01"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.INVALID_DATE_RANGE));
    }

    @Test
    void getReport_InvalidReportType_Returns400() throws Exception {
        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);
        when(reportService.getReport("UNKNOWN", from, to, "DAY", null)).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_REPORT_TYPE)
        );

        mockMvc
            .perform(get("/api/v1/reports/UNKNOWN").param("from", "2026-10-01").param("to", "2026-10-31"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.INVALID_REPORT_TYPE));
    }

    @Test
    void getReport_ReportNotAllowed_Returns403() throws Exception {
        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);
        when(reportService.getReport("POINTS", from, to, "DAY", null)).thenThrow(
            new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.REPORT_NOT_ALLOWED)
        );

        mockMvc
            .perform(get("/api/v1/reports/POINTS").param("from", "2026-10-01").param("to", "2026-10-31"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.REPORT_NOT_ALLOWED));
    }

    @Test
    void getReport_ScopeViolation_Returns403() throws Exception {
        LocalDate from = LocalDate.of(2026, 10, 1);
        LocalDate to = LocalDate.of(2026, 10, 31);
        when(reportService.getReport("REVENUE", from, to, "DAY", "2")).thenThrow(
            new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.SCOPE_VIOLATION)
        );

        mockMvc
            .perform(get("/api/v1/reports/REVENUE").param("from", "2026-10-01").param("to", "2026-10-31").param("storeIds", "2"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.SCOPE_VIOLATION));
    }
}
