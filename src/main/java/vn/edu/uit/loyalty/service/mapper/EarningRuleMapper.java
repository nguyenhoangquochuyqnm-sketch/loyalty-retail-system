package vn.edu.uit.loyalty.service.mapper;

import org.mapstruct.*;
import vn.edu.uit.loyalty.domain.EarningRule;
import vn.edu.uit.loyalty.domain.ProductCategory;
import vn.edu.uit.loyalty.service.dto.EarningRuleDTO;
import vn.edu.uit.loyalty.service.dto.ProductCategoryDTO;

/**
 * Mapper for the entity {@link EarningRule} and its DTO {@link EarningRuleDTO}.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface EarningRuleMapper extends EntityMapper<EarningRuleDTO, EarningRule> {
    @Mapping(target = "category", source = "category", qualifiedByName = "productCategoryName")
    EarningRuleDTO toDto(EarningRule s);

    @Named("productCategoryName")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "name", source = "name")
    ProductCategoryDTO toDtoProductCategoryName(ProductCategory productCategory);
}
