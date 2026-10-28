package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;
import vn.edu.uit.loyalty.service.dto.response.InvoiceResponseDTO;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.InvoiceItem} entity.
 */
@Getter
@Setter
@SuppressWarnings("common-java:DuplicatedBlocks")
public class InvoiceItemDTO implements Serializable {

    private Long id;

    @NotNull
    private String productName;

    @NotNull
    private String categoryName;

    @NotNull
    private Long categoryId;

    @NotNull
    private BigDecimal unitPrice;

    @NotNull
    private Integer quantity;

    @NotNull
    private BigDecimal lineTotal;

    @NotNull
    private InvoiceResponseDTO invoice;

    @NotNull
    private ProductDTO product;

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof InvoiceItemDTO)) {
            return false;
        }

        InvoiceItemDTO invoiceItemDTO = (InvoiceItemDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, invoiceItemDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "InvoiceItemDTO{" +
                "id=" + getId() +
                ", productName='" + getProductName() + "'" +
                ", categoryName='" + getCategoryName() + "'" +
                ", categoryId=" + getCategoryId() +
                ", unitPrice=" + getUnitPrice() +
                ", quantity=" + getQuantity() +
                ", lineTotal=" + getLineTotal() +
                ", invoice=" + getInvoice() +
                ", product=" + getProduct() +
                "}";
    }
}
