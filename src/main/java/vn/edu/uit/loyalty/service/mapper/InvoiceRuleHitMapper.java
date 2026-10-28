package vn.edu.uit.loyalty.service.mapper;

import org.mapstruct.*;
import vn.edu.uit.loyalty.domain.EarningRule;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.InvoiceRuleHit;
import vn.edu.uit.loyalty.service.dto.EarningRuleDTO;
import vn.edu.uit.loyalty.service.dto.InvoiceRuleHitDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceResponseDTO;

/**
 * Mapper for the entity {@link InvoiceRuleHit} and its DTO
 * {@link InvoiceRuleHitDTO}.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface InvoiceRuleHitMapper extends EntityMapper<InvoiceRuleHitDTO, InvoiceRuleHit> {
    @Mapping(target = "invoice", source = "invoice", qualifiedByName = "invoiceInvoiceNo")
    @Mapping(target = "rule", source = "rule", qualifiedByName = "earningRuleName")
    InvoiceRuleHitDTO toDto(InvoiceRuleHit s);

    @Named("invoiceInvoiceNo")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "invoiceNo", source = "invoiceNo")
    InvoiceResponseDTO toDtoInvoiceInvoiceNo(Invoice invoice);

    @Named("earningRuleName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    EarningRuleDTO toDtoEarningRuleName(EarningRule earningRule);
}
