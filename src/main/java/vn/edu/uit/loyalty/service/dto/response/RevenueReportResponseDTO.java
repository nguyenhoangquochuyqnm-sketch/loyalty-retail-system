package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.annotation.Nullable;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record RevenueReportResponseDTO(
    boolean empty,
    RevenueSummaryDTO summary,
    List<RevenueSeriesItemDTO> series,
    @JsonInclude(JsonInclude.Include.NON_NULL) @Nullable List<RevenueByStoreItemDTO> byStore,
    List<Long> excludedStores
) implements ReportResponseDTO {
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record RevenueSummaryDTO(BigDecimal totalRevenue, long totalInvoices, BigDecimal averageOrderValue) implements Serializable {}

    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record RevenueSeriesItemDTO(String period, BigDecimal revenue, long invoiceCount) implements Serializable {}

    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record RevenueByStoreItemDTO(Long storeId, String storeName, BigDecimal revenue, long invoiceCount) implements Serializable {}
}
