package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.Product;
import vn.edu.uit.loyalty.domain.ProductCategory;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.CategoryStatus;
import vn.edu.uit.loyalty.domain.enumeration.ProductStatus;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.ProductCategoryRepository;
import vn.edu.uit.loyalty.repository.ProductRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.request.ProductRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateProductStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.ProductResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.ProductStatusResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductCategoryRepository productCategoryRepository;

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private ProductService productService;

    private MockedStatic<SecurityUtils> mockedSecurityUtils;

    @BeforeEach
    void setUp() {
        mockedSecurityUtils = mockStatic(SecurityUtils.class);
    }

    @AfterEach
    void tearDown() {
        mockedSecurityUtils.close();
    }

    @Test
    void getProducts_defaultStatusActive_success() {
        ProductCategory category = new ProductCategory();
        category.setId(5L);
        category.setName("Beverages");
        category.setStatus(CategoryStatus.ACTIVE);

        Product product = Product.builder()
            .id(101L)
            .code("PRD-001")
            .name("Premium Coffee")
            .price(new BigDecimal("50000.00"))
            .status(ProductStatus.ACTIVE)
            .category(category)
            .build();

        Page<Product> page = new PageImpl<>(List.of(product), Pageable.ofSize(20), 1);
        when(productRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

        PageResponseDTO<ProductResponseDTO> response = productService.getProducts(null, null, null, 1, 20);

        assertThat(response).isNotNull();
        assertThat(response.data()).hasSize(1);
        ProductResponseDTO item = response.data().get(0);
        assertThat(item.id()).isEqualTo(101L);
        assertThat(item.code()).isEqualTo("PRD-001");
        assertThat(item.name()).isEqualTo("Premium Coffee");
        assertThat(item.price()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(item.categoryId()).isEqualTo(5L);
        assertThat(item.categoryName()).isEqualTo("Beverages");
        assertThat(item.status()).isEqualTo(ProductStatus.ACTIVE);

        assertThat(response.pagination().page()).isEqualTo(1);
        assertThat(response.pagination().size()).isEqualTo(20);
        assertThat(response.pagination().totalElements()).isEqualTo(1);
        assertThat(response.pagination().totalPages()).isEqualTo(1);
    }

    @Test
    void getProducts_inactiveAllowedForAdmin() {
        mockedSecurityUtils.when(() -> SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN)).thenReturn(true);

        Page<Product> emptyPage = new PageImpl<>(List.of(), Pageable.ofSize(20), 0);
        when(productRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(emptyPage);

        PageResponseDTO<ProductResponseDTO> response = productService.getProducts(null, null, "INACTIVE", 1, 20);

        assertThat(response).isNotNull();
        assertThat(response.data()).isEmpty();
    }

    @Test
    void getProducts_inactiveForbiddenForNonAdmin() {
        mockedSecurityUtils.when(() -> SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN)).thenReturn(false);

        assertThatThrownBy(() -> productService.getProducts(null, null, "INACTIVE", 1, 20))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
            });

        verifyNoInteractions(productRepository);
    }

    @Test
    void getProducts_invalidStatus_throwsBadRequest() {
        assertThatThrownBy(() -> productService.getProducts(null, null, "UNKNOWN_STATUS", 1, 20))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            });

        verifyNoInteractions(productRepository);
    }

    @Test
    void getProducts_paginationBoundsClamped() {
        Page<Product> emptyPage = new PageImpl<>(List.of(), Pageable.ofSize(100), 0);
        when(productRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(emptyPage);

        // page < 1 should clamp to 1, size > 100 should clamp to 100
        PageResponseDTO<ProductResponseDTO> response = productService.getProducts(null, null, null, -5, 200);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(productRepository).findAll(any(Specification.class), pageableCaptor.capture());

        Pageable usedPageable = pageableCaptor.getValue();
        assertThat(usedPageable.getPageNumber()).isEqualTo(0); // 0-based for spring page 1
        assertThat(usedPageable.getPageSize()).isEqualTo(100); // capped at 100

        assertThat(response.pagination().page()).isEqualTo(1);
        assertThat(response.pagination().size()).isEqualTo(100);
    }

    @Test
    void createProduct_success() {
        ProductCategory category = ProductCategory.builder().id(5L).name("Beverages").status(CategoryStatus.ACTIVE).build();
        ProductRequestDTO request = new ProductRequestDTO("PRD-001", "Premium Coffee", new BigDecimal("50000"), 5L);

        when(productRepository.existsByCodeIgnoreCase("PRD-001")).thenReturn(false);
        when(productCategoryRepository.findById(5L)).thenReturn(Optional.of(category));
        when(productRepository.saveAndFlush(any(Product.class))).thenAnswer(invocation -> {
            Product p = invocation.getArgument(0);
            p.setId(101L);
            return p;
        });

        ProductResponseDTO response = productService.createProduct(request);

        assertThat(response.id()).isEqualTo(101L);
        assertThat(response.code()).isEqualTo("PRD-001");
        assertThat(response.name()).isEqualTo("Premium Coffee");
        assertThat(response.price()).isEqualByComparingTo(new BigDecimal("50000"));
        assertThat(response.categoryId()).isEqualTo(5L);
        assertThat(response.categoryName()).isEqualTo("Beverages");
        assertThat(response.status()).isEqualTo(ProductStatus.ACTIVE);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(ProductStatus.ACTIVE);
    }

    @Test
    void createProduct_duplicateCode_throwsConflict() {
        ProductRequestDTO request = new ProductRequestDTO("PRD-001", "Premium Coffee", new BigDecimal("50000"), 5L);

        when(productRepository.existsByCodeIgnoreCase("PRD-001")).thenReturn(true);

        assertThatThrownBy(() -> productService.createProduct(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.DUPLICATE_CODE);
            });

        verify(productRepository, never()).saveAndFlush(any());
        verifyNoInteractions(productCategoryRepository);
    }

    @Test
    void createProduct_categoryNotFound_throwsBadRequest() {
        ProductRequestDTO request = new ProductRequestDTO("PRD-001", "Premium Coffee", new BigDecimal("50000"), 99L);

        when(productRepository.existsByCodeIgnoreCase("PRD-001")).thenReturn(false);
        when(productCategoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.createProduct(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
            });

        verify(productRepository, never()).saveAndFlush(any());
    }

    @Test
    void createProduct_categoryInactive_throwsBadRequest() {
        ProductCategory inactiveCategory = ProductCategory.builder().id(5L).name("Beverages").status(CategoryStatus.INACTIVE).build();
        ProductRequestDTO request = new ProductRequestDTO("PRD-001", "Premium Coffee", new BigDecimal("50000"), 5L);

        when(productRepository.existsByCodeIgnoreCase("PRD-001")).thenReturn(false);
        when(productCategoryRepository.findById(5L)).thenReturn(Optional.of(inactiveCategory));

        assertThatThrownBy(() -> productService.createProduct(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
            });

        verify(productRepository, never()).saveAndFlush(any());
    }

    @Test
    void createProduct_dataIntegrityViolation_throwsConflict() {
        ProductCategory category = ProductCategory.builder().id(5L).name("Beverages").status(CategoryStatus.ACTIVE).build();
        ProductRequestDTO request = new ProductRequestDTO("PRD-001", "Premium Coffee", new BigDecimal("50000"), 5L);

        when(productRepository.existsByCodeIgnoreCase("PRD-001")).thenReturn(false);
        when(productCategoryRepository.findById(5L)).thenReturn(Optional.of(category));
        when(productRepository.saveAndFlush(any(Product.class))).thenThrow(new DataIntegrityViolationException("unique_code"));

        assertThatThrownBy(() -> productService.createProduct(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.DUPLICATE_CODE);
            });
    }

    @Test
    void updateProduct_success() {
        Long id = 101L;
        ProductCategory oldCategory = ProductCategory.builder().id(5L).name("Beverages").status(CategoryStatus.ACTIVE).build();
        ProductCategory newCategory = ProductCategory.builder().id(6L).name("Snacks").status(CategoryStatus.ACTIVE).build();
        Product existing = Product.builder()
            .id(id)
            .code("PRD-001")
            .name("Premium Coffee")
            .price(new BigDecimal("50000"))
            .category(oldCategory)
            .status(ProductStatus.ACTIVE)
            .build();
        ProductRequestDTO request = new ProductRequestDTO("PRD-002", "Matcha Cookie", new BigDecimal("35000"), 6L);

        when(productRepository.findById(id)).thenReturn(Optional.of(existing));
        when(productRepository.existsByCodeIgnoreCaseAndIdNot("PRD-002", id)).thenReturn(false);
        when(productCategoryRepository.findById(6L)).thenReturn(Optional.of(newCategory));
        when(productRepository.saveAndFlush(existing)).thenReturn(existing);

        ProductResponseDTO response = productService.updateProduct(id, request);

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.code()).isEqualTo("PRD-002");
        assertThat(response.name()).isEqualTo("Matcha Cookie");
        assertThat(response.price()).isEqualByComparingTo(new BigDecimal("35000"));
        assertThat(response.categoryId()).isEqualTo(6L);
        assertThat(response.categoryName()).isEqualTo("Snacks");
        assertThat(response.status()).isEqualTo(ProductStatus.ACTIVE);
        verify(productRepository).saveAndFlush(existing);
    }

    @Test
    void updateProduct_notFound_throwsResourceNotFound() {
        ProductRequestDTO request = new ProductRequestDTO("PRD-002", "Matcha Cookie", new BigDecimal("35000"), 6L);

        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.updateProduct(99L, request)).isInstanceOf(ResourceNotFoundException.class);

        verify(productRepository, never()).saveAndFlush(any());
        verifyNoInteractions(productCategoryRepository);
    }

    @Test
    void updateProduct_duplicateCode_throwsConflict() {
        Long id = 101L;
        Product existing = Product.builder().id(id).code("PRD-001").name("Premium Coffee").status(ProductStatus.ACTIVE).build();
        ProductRequestDTO request = new ProductRequestDTO("PRD-002", "Premium Coffee", new BigDecimal("50000"), 5L);

        when(productRepository.findById(id)).thenReturn(Optional.of(existing));
        when(productRepository.existsByCodeIgnoreCaseAndIdNot("PRD-002", id)).thenReturn(true);

        assertThatThrownBy(() -> productService.updateProduct(id, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.DUPLICATE_CODE);
            });

        verify(productRepository, never()).saveAndFlush(any());
        verifyNoInteractions(productCategoryRepository);
    }

    @Test
    void updateProduct_categoryNotFound_throwsBadRequest() {
        Long id = 101L;
        Product existing = Product.builder().id(id).code("PRD-001").name("Premium Coffee").status(ProductStatus.ACTIVE).build();
        ProductRequestDTO request = new ProductRequestDTO("PRD-001", "Premium Coffee", new BigDecimal("55000"), 99L);

        when(productRepository.findById(id)).thenReturn(Optional.of(existing));
        when(productRepository.existsByCodeIgnoreCaseAndIdNot("PRD-001", id)).thenReturn(false);
        when(productCategoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.updateProduct(id, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
            });

        verify(productRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateProduct_categoryInactive_throwsBadRequest() {
        Long id = 101L;
        Product existing = Product.builder().id(id).code("PRD-001").name("Premium Coffee").status(ProductStatus.ACTIVE).build();
        ProductCategory inactiveCategory = ProductCategory.builder().id(5L).name("Beverages").status(CategoryStatus.INACTIVE).build();
        ProductRequestDTO request = new ProductRequestDTO("PRD-001", "Premium Coffee", new BigDecimal("55000"), 5L);

        when(productRepository.findById(id)).thenReturn(Optional.of(existing));
        when(productRepository.existsByCodeIgnoreCaseAndIdNot("PRD-001", id)).thenReturn(false);
        when(productCategoryRepository.findById(5L)).thenReturn(Optional.of(inactiveCategory));

        assertThatThrownBy(() -> productService.updateProduct(id, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
            });

        verify(productRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateProduct_dataIntegrityViolation_throwsConflict() {
        Long id = 101L;
        ProductCategory category = ProductCategory.builder().id(5L).name("Beverages").status(CategoryStatus.ACTIVE).build();
        Product existing = Product.builder().id(id).code("PRD-001").name("Premium Coffee").status(ProductStatus.ACTIVE).build();
        ProductRequestDTO request = new ProductRequestDTO("PRD-002", "Premium Coffee", new BigDecimal("55000"), 5L);

        when(productRepository.findById(id)).thenReturn(Optional.of(existing));
        when(productRepository.existsByCodeIgnoreCaseAndIdNot("PRD-002", id)).thenReturn(false);
        when(productCategoryRepository.findById(5L)).thenReturn(Optional.of(category));
        when(productRepository.saveAndFlush(existing)).thenThrow(new DataIntegrityViolationException("unique_code"));

        assertThatThrownBy(() -> productService.updateProduct(id, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.DUPLICATE_CODE);
            });
    }

    @Test
    void updateProductStatus_deactivate_updatesStatusAndWritesAuditLog() {
        Long id = 101L;
        Product existing = Product.builder().id(id).code("PRD-001").name("Premium Coffee").status(ProductStatus.ACTIVE).build();
        Product saved = Product.builder().id(id).code("PRD-001").name("Premium Coffee").status(ProductStatus.INACTIVE).build();
        UserAccount actor = UserAccount.builder().id(99L).email("admin@loyalty.vn").build();

        when(productRepository.findById(id)).thenReturn(Optional.of(existing));
        when(productRepository.saveAndFlush(existing)).thenReturn(saved);
        mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(99L));
        when(userAccountRepository.findById(99L)).thenReturn(Optional.of(actor));

        ProductStatusResponseDTO response = productService.updateProductStatus(
            id,
            new UpdateProductStatusRequestDTO(ProductStatus.INACTIVE)
        );

        assertThat(response).isEqualTo(new ProductStatusResponseDTO(id, ProductStatus.INACTIVE));
        assertThat(existing.getStatus()).isEqualTo(ProductStatus.INACTIVE);

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(logCaptor.capture());
        AuditLog log = logCaptor.getValue();
        assertThat(log.getAction()).isEqualTo("PRODUCT_STATUS_UPDATED");
        assertThat(log.getEntityType()).isEqualTo("PRODUCT");
        assertThat(log.getEntityId()).isEqualTo(id);
        assertThat(log.getOldValue()).isEqualTo("ACTIVE");
        assertThat(log.getNewValue()).isEqualTo("INACTIVE");
        assertThat(log.getActor()).isEqualTo(actor);
        assertThat(log.getCreatedAt()).isNotNull();
    }

    @Test
    void updateProductStatus_activate_updatesStatusAndWritesAuditLog() {
        Long id = 101L;
        Product existing = Product.builder().id(id).code("PRD-001").name("Premium Coffee").status(ProductStatus.INACTIVE).build();
        Product saved = Product.builder().id(id).code("PRD-001").name("Premium Coffee").status(ProductStatus.ACTIVE).build();

        when(productRepository.findById(id)).thenReturn(Optional.of(existing));
        when(productRepository.saveAndFlush(existing)).thenReturn(saved);
        mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.empty());
        mockedSecurityUtils.when(SecurityUtils::getCurrentUserLogin).thenReturn(Optional.empty());

        ProductStatusResponseDTO response = productService.updateProductStatus(id, new UpdateProductStatusRequestDTO(ProductStatus.ACTIVE));

        assertThat(response).isEqualTo(new ProductStatusResponseDTO(id, ProductStatus.ACTIVE));

        ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(logCaptor.capture());
        AuditLog log = logCaptor.getValue();
        assertThat(log.getAction()).isEqualTo("PRODUCT_STATUS_UPDATED");
        assertThat(log.getEntityType()).isEqualTo("PRODUCT");
        assertThat(log.getOldValue()).isEqualTo("INACTIVE");
        assertThat(log.getNewValue()).isEqualTo("ACTIVE");
        assertThat(log.getActor()).isNull();
    }

    @Test
    void updateProductStatus_notFound_throwsResourceNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
            productService.updateProductStatus(99L, new UpdateProductStatusRequestDTO(ProductStatus.INACTIVE))
        ).isInstanceOf(ResourceNotFoundException.class);

        verify(productRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }
}
