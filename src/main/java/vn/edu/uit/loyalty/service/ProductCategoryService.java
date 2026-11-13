package vn.edu.uit.loyalty.service;

import jakarta.annotation.Nullable;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.ProductCategory;
import vn.edu.uit.loyalty.domain.enumeration.CategoryStatus;
import vn.edu.uit.loyalty.repository.ProductCategoryRepository;
import vn.edu.uit.loyalty.service.dto.response.CategoryResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.DataResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;

@Service
@Transactional
public class ProductCategoryService {

    private static final Logger LOG = LoggerFactory.getLogger(ProductCategoryService.class);

    @Autowired
    private ProductCategoryRepository productCategoryRepository;

    @Transactional(readOnly = true)
    public DataResponseDTO<CategoryResponseDTO> getAllCategories(@Nullable String status) {
        LOG.debug("Request to get all ProductCategories - status: {}", status);

        List<ProductCategory> categories;

        if (status != null && !status.isBlank()) {
            CategoryStatus categoryStatus;
            try {
                categoryStatus = CategoryStatus.valueOf(status.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_STATUS);
            }
            categories = this.productCategoryRepository.findByStatusOrderByIdAsc(categoryStatus);
        } else categories = this.productCategoryRepository.findAllByOrderByIdAsc();

        return DataResponseDTO.of(categories.stream().map(CategoryResponseDTO::fromEntity).toList());
    }
}
