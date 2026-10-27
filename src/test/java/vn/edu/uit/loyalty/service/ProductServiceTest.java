package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Product;
import vn.edu.uit.loyalty.domain.ProductCategory;
import vn.edu.uit.loyalty.domain.enumeration.CategoryStatus;
import vn.edu.uit.loyalty.domain.enumeration.ProductStatus;
import vn.edu.uit.loyalty.repository.ProductRepository;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.ProductResponseDTO;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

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
    void delete_success() {
        Long productId = 42L;
        productService.delete(productId);
        verify(productRepository).deleteById(productId);
    }
}
