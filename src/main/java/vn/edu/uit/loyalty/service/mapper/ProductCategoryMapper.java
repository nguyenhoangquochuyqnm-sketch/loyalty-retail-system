package vn.edu.uit.loyalty.service.mapper;

import org.mapstruct.*;
import vn.edu.uit.loyalty.domain.ProductCategory;
import vn.edu.uit.loyalty.service.dto.ProductCategoryDTO;

/**
 * Mapper for the entity {@link ProductCategory} and its DTO {@link ProductCategoryDTO}.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ProductCategoryMapper extends EntityMapper<ProductCategoryDTO, ProductCategory> {}
