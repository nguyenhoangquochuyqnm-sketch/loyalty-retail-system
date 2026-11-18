package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.Serializable;
import java.util.List;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record PointsReportResponseDTO(
    boolean empty,
    PointsSummaryDTO summary,
    List<PointsSeriesItemDTO> series
) implements ReportResponseDTO {
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record PointsSummaryDTO(long totalEarned, long totalRedeemed, double redemptionRate) implements Serializable {}

    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record PointsSeriesItemDTO(String period, long earned, long redeemed) implements Serializable {}
}
