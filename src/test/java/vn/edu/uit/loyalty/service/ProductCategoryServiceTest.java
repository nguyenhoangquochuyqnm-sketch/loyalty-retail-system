package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.ProductCategory;
import vn.edu.uit.loyalty.domain.enumeration.CategoryStatus;
import vn.edu.uit.loyalty.repository.ProductCategoryRepository;
import vn.edu.uit.loyalty.service.dto.response.CategoryResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.DataResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;

@ExtendWith(MockitoExtension.class)
class ProductCategoryServiceTest {

    @Mock
    private ProductCategoryRepository productCategoryRepository;

    @InjectMocks
    private ProductCategoryService productCategoryService;

    @Test
    void getAllCategories_noStatus_returnsAllCategoriesOrderedById() {
        ProductCategory beverages = ProductCategory.builder().id(1L).name("Beverages").status(CategoryStatus.ACTIVE).build();
        ProductCategory snacks = ProductCategory.builder().id(2L).name("Snacks").status(CategoryStatus.INACTIVE).build();

        when(productCategoryRepository.findAllByOrderByIdAsc()).thenReturn(List.of(beverages, snacks));

        DataResponseDTO<CategoryResponseDTO> response = productCategoryService.getAllCategories(null);

        assertThat(response.data()).hasSize(2);
        assertThat(response.data().get(0)).isEqualTo(new CategoryResponseDTO(1L, "Beverages", CategoryStatus.ACTIVE));
        assertThat(response.data().get(1)).isEqualTo(new CategoryResponseDTO(2L, "Snacks", CategoryStatus.INACTIVE));
        verify(productCategoryRepository).findAllByOrderByIdAsc();
    }

    @Test
    void getAllCategories_blankStatus_returnsAllCategories() {
        when(productCategoryRepository.findAllByOrderByIdAsc()).thenReturn(List.of());

        DataResponseDTO<CategoryResponseDTO> response = productCategoryService.getAllCategories("   ");

        assertThat(response.data()).isEmpty();
        verify(productCategoryRepository).findAllByOrderByIdAsc();
    }

    @Test
    void getAllCategories_activeStatus_returnsFilteredCategories() {
        ProductCategory beverages = ProductCategory.builder().id(1L).name("Beverages").status(CategoryStatus.ACTIVE).build();

        when(productCategoryRepository.findByStatusOrderByIdAsc(CategoryStatus.ACTIVE)).thenReturn(List.of(beverages));

        DataResponseDTO<CategoryResponseDTO> response = productCategoryService.getAllCategories(" active ");

        assertThat(response.data()).containsExactly(new CategoryResponseDTO(1L, "Beverages", CategoryStatus.ACTIVE));
        verify(productCategoryRepository).findByStatusOrderByIdAsc(CategoryStatus.ACTIVE);
    }

    @Test
    void getAllCategories_inactiveStatus_returnsFilteredCategories() {
        ProductCategory snacks = ProductCategory.builder().id(2L).name("Snacks").status(CategoryStatus.INACTIVE).build();

        when(productCategoryRepository.findByStatusOrderByIdAsc(CategoryStatus.INACTIVE)).thenReturn(List.of(snacks));

        DataResponseDTO<CategoryResponseDTO> response = productCategoryService.getAllCategories("INACTIVE");

        assertThat(response.data()).containsExactly(new CategoryResponseDTO(2L, "Snacks", CategoryStatus.INACTIVE));
        verify(productCategoryRepository).findByStatusOrderByIdAsc(CategoryStatus.INACTIVE);
    }

    @Test
    void getAllCategories_invalidStatus_throwsBadRequest() {
        assertThatThrownBy(() -> productCategoryService.getAllCategories("ARCHIVED"))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVALID_STATUS);
            });

        verifyNoInteractions(productCategoryRepository);
    }
}
