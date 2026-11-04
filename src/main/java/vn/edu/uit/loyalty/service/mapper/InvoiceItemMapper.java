package vn.edu.uit.loyalty.service.mapper;

import org.mapstruct.*;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.InvoiceItem;
import vn.edu.uit.loyalty.domain.Product;
import vn.edu.uit.loyalty.service.dto.InvoiceItemDTO;
import vn.edu.uit.loyalty.service.dto.ProductDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceResponseDTO;

/**
 * Mapper for the entity {@link InvoiceItem} and its DTO {@link InvoiceItemDTO}.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface InvoiceItemMapper extends EntityMapper<InvoiceItemDTO, InvoiceItem> {
    @Mapping(target = "invoice", source = "invoice", qualifiedByName = "invoiceInvoiceNo")
    @Mapping(target = "product", source = "product", qualifiedByName = "productCode")
    InvoiceItemDTO toDto(InvoiceItem s);

    @Named("invoiceInvoiceNo")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "invoiceNo", source = "invoiceNo")
    InvoiceResponseDTO toDtoInvoiceInvoiceNo(Invoice invoice);

    @Named("productCode")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "code", source = "code")
    ProductDTO toDtoProductCode(Product product);
}
