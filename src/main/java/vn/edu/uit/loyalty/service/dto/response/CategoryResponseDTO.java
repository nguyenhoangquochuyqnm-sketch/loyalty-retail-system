package vn.edu.uit.loyalty.service.dto.response;

import java.io.Serializable;
import vn.edu.uit.loyalty.domain.ProductCategory;
import vn.edu.uit.loyalty.domain.enumeration.CategoryStatus;

public record CategoryResponseDTO(Long id, String name, CategoryStatus status) implements Serializable {
    public static CategoryResponseDTO fromEntity(ProductCategory category) {
        return new CategoryResponseDTO(category.getId(), category.getName(), category.getStatus());
    }
}
