package vn.edu.uit.loyalty.service.dto.response;

import java.math.BigDecimal;
import java.math.RoundingMode;
import vn.edu.uit.loyalty.domain.Product;
import vn.edu.uit.loyalty.domain.enumeration.ProductStatus;

public record ProductResponseDTO(
    Long id,
    String code,
    String name,
    BigDecimal price,
    Long categoryId,
    String categoryName,
    ProductStatus status
) {
    public static ProductResponseDTO fromEntity(Product product) {
        Long catId = product.getCategory() != null ? product.getCategory().getId() : null;
        String catName = product.getCategory() != null ? product.getCategory().getName() : null;
        BigDecimal roundedPrice = product.getPrice() != null ? product.getPrice().setScale(0, RoundingMode.HALF_UP) : null;
        return new ProductResponseDTO(
            product.getId(),
            product.getCode(),
            product.getName(),
            roundedPrice,
            catId,
            catName,
            product.getStatus()
        );
    }
}
