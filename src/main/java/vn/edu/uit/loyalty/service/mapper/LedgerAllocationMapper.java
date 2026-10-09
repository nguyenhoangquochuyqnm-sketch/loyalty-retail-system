package vn.edu.uit.loyalty.service.mapper;

import org.mapstruct.*;
import vn.edu.uit.loyalty.domain.Ledger;
import vn.edu.uit.loyalty.domain.LedgerAllocation;
import vn.edu.uit.loyalty.service.dto.LedgerAllocationDTO;
import vn.edu.uit.loyalty.service.dto.LedgerDTO;

/**
 * Mapper for the entity {@link LedgerAllocation} and its DTO {@link LedgerAllocationDTO}.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface LedgerAllocationMapper extends EntityMapper<LedgerAllocationDTO, LedgerAllocation> {
    @Mapping(target = "spendLedger", source = "spendLedger", qualifiedByName = "ledgerId")
    @Mapping(target = "earnLedger", source = "earnLedger", qualifiedByName = "ledgerId")
    LedgerAllocationDTO toDto(LedgerAllocation s);

    @Named("ledgerId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    LedgerDTO toDtoLedgerId(Ledger ledger);
}
