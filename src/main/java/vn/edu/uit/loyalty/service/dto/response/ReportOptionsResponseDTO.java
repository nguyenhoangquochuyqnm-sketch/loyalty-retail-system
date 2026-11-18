package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.Serializable;
import java.util.List;
import vn.edu.uit.loyalty.domain.Store;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record ReportOptionsResponseDTO(List<String> reportTypes, List<StoreFilterOptionDTO> storeFilter) implements Serializable {
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record StoreFilterOptionDTO(Long id, String name) implements Serializable {
        public static StoreFilterOptionDTO fromEntity(Store store) {
            return new StoreFilterOptionDTO(store.getId(), store.getName());
        }
    }
}
