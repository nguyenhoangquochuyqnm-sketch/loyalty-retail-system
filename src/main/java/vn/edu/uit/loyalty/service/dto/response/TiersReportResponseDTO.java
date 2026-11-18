package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.Serializable;
import java.util.List;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record TiersReportResponseDTO(
    boolean empty,
    TiersSummaryDTO summary,
    List<TierDistributionItemDTO> distribution
) implements ReportResponseDTO {
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record TiersSummaryDTO(long totalMembers, double upgradeRate) implements Serializable {}

    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record TierDistributionItemDTO(String tier, long count, double percentage) implements Serializable {}
}
