package vn.edu.uit.loyalty.service;

import jakarta.annotation.Nullable;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.EarningRule;
import vn.edu.uit.loyalty.domain.ProductCategory;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.CategoryStatus;
import vn.edu.uit.loyalty.domain.enumeration.RuleStatus;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.EarningRuleRepository;
import vn.edu.uit.loyalty.repository.ProductCategoryRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.request.CategoryRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateCategoryStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.CategoryResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.CategoryStatusResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.DataResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@Service
@Transactional
public class ProductCategoryService {

    private static final Logger LOG = LoggerFactory.getLogger(ProductCategoryService.class);

    @Autowired
    private ProductCategoryRepository productCategoryRepository;

    @Autowired
    private EarningRuleRepository earningRuleRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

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

    public CategoryResponseDTO createCategory(CategoryRequestDTO request) {
        LOG.debug("Request to create ProductCategory : {}", request);

        if (this.productCategoryRepository.existsByNameIgnoreCase(request.name())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_NAME);
        }

        ProductCategory category = ProductCategory.builder().name(request.name()).status(CategoryStatus.ACTIVE).build();
        return saveCategory(category);
    }

    public CategoryResponseDTO updateCategory(Long id, CategoryRequestDTO request) {
        LOG.debug("Request to update ProductCategory : {}, {}", id, request);

        ProductCategory category = this.productCategoryRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("ProductCategory", id));

        if (this.productCategoryRepository.existsByNameIgnoreCaseAndIdNot(request.name(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_NAME);
        }

        category.setName(request.name());
        return saveCategory(category);
    }

    public CategoryStatusResponseDTO updateCategoryStatus(Long id, UpdateCategoryStatusRequestDTO request) {
        LOG.debug("Request to update ProductCategory status : {}, {}", id, request);

        ProductCategory category = this.productCategoryRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("ProductCategory", id));

        if (request.status() == CategoryStatus.INACTIVE && !Boolean.TRUE.equals(request.confirm())) {
            List<String> activeRules = this.earningRuleRepository
                .findByCategoryIdAndStatus(id, RuleStatus.ACTIVE)
                .stream()
                .map(EarningRule::getName)
                .toList();
            if (!activeRules.isEmpty()) {
                ResponseStatusException ex = new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.CONFIRMATION_REQUIRED);
                ex.getBody().setProperty("activeRules", activeRules);
                throw ex;
            }
        }

        CategoryStatus previousStatus = category.getStatus();
        category.setStatus(request.status());
        ProductCategory saved = this.productCategoryRepository.saveAndFlush(category);

        UserAccount actor = SecurityUtils.getCurrentUserId()
            .flatMap(this.userAccountRepository::findById)
            .or(() -> SecurityUtils.getCurrentUserLogin().flatMap(this.userAccountRepository::findOneByEmailIgnoreCase))
            .orElse(null);

        AuditLog auditLog = AuditLog.builder()
            .action("CATEGORY_STATUS_UPDATED")
            .entityType("PRODUCT_CATEGORY")
            .entityId(saved.getId())
            .oldValue(previousStatus.name())
            .newValue(saved.getStatus().name())
            .createdAt(Instant.now())
            .actor(actor)
            .build();

        this.auditLogRepository.save(auditLog);

        return new CategoryStatusResponseDTO(saved.getId(), saved.getStatus());
    }

    // ──────────────────────────────────────────────────────────────
    // HELPER METHODS
    // ──────────────────────────────────────────────────────────────

    private CategoryResponseDTO saveCategory(ProductCategory category) {
        try {
            ProductCategory saved = this.productCategoryRepository.saveAndFlush(category);
            return CategoryResponseDTO.fromEntity(saved);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_NAME);
        }
    }
}
