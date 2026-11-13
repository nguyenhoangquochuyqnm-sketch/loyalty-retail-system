package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.ProductCategory;
import vn.edu.uit.loyalty.domain.enumeration.CategoryStatus;
import vn.edu.uit.loyalty.repository.ProductCategoryRepository;
import vn.edu.uit.loyalty.service.dto.request.CategoryRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.CategoryResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.DataResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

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

    @Test
    void createCategory_success_createsActiveCategory() {
        CategoryRequestDTO request = new CategoryRequestDTO("  Electronics  ");
        ProductCategory saved = ProductCategory.builder().id(3L).name("Electronics").status(CategoryStatus.ACTIVE).build();

        when(productCategoryRepository.existsByNameIgnoreCase("Electronics")).thenReturn(false);
        when(productCategoryRepository.saveAndFlush(any(ProductCategory.class))).thenReturn(saved);

        CategoryResponseDTO response = productCategoryService.createCategory(request);

        assertThat(response).isEqualTo(new CategoryResponseDTO(3L, "Electronics", CategoryStatus.ACTIVE));

        ArgumentCaptor<ProductCategory> captor = ArgumentCaptor.forClass(ProductCategory.class);
        verify(productCategoryRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("Electronics");
        assertThat(captor.getValue().getStatus()).isEqualTo(CategoryStatus.ACTIVE);
    }

    @Test
    void createCategory_duplicateName_throwsConflict() {
        CategoryRequestDTO request = new CategoryRequestDTO("Beverages");
        when(productCategoryRepository.existsByNameIgnoreCase("Beverages")).thenReturn(true);

        assertThatThrownBy(() -> productCategoryService.createCategory(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.DUPLICATE_NAME);
            });

        verify(productCategoryRepository, never()).saveAndFlush(any());
    }

    @Test
    void createCategory_dataIntegrityViolation_throwsConflict() {
        CategoryRequestDTO request = new CategoryRequestDTO("Beverages");
        when(productCategoryRepository.existsByNameIgnoreCase("Beverages")).thenReturn(false);
        when(productCategoryRepository.saveAndFlush(any(ProductCategory.class))).thenThrow(
            new DataIntegrityViolationException("duplicate key")
        );

        assertThatThrownBy(() -> productCategoryService.createCategory(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.DUPLICATE_NAME);
            });
    }

    @Test
    void updateCategory_success_updatesNameAndPreservesStatus() {
        Long id = 1L;
        ProductCategory existing = ProductCategory.builder().id(id).name("Beverages").status(CategoryStatus.ACTIVE).build();
        ProductCategory updated = ProductCategory.builder().id(id).name("Drinks").status(CategoryStatus.ACTIVE).build();

        when(productCategoryRepository.findById(id)).thenReturn(Optional.of(existing));
        when(productCategoryRepository.existsByNameIgnoreCaseAndIdNot("Drinks", id)).thenReturn(false);
        when(productCategoryRepository.saveAndFlush(existing)).thenReturn(updated);

        CategoryResponseDTO response = productCategoryService.updateCategory(id, new CategoryRequestDTO("  Drinks  "));

        assertThat(response).isEqualTo(new CategoryResponseDTO(id, "Drinks", CategoryStatus.ACTIVE));
        assertThat(existing.getName()).isEqualTo("Drinks");
        verify(productCategoryRepository).saveAndFlush(existing);
    }

    @Test
    void updateCategory_notFound_throwsResourceNotFound() {
        when(productCategoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productCategoryService.updateCategory(99L, new CategoryRequestDTO("Drinks"))).isInstanceOf(
            ResourceNotFoundException.class
        );

        verify(productCategoryRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateCategory_duplicateName_throwsConflict() {
        Long id = 1L;
        ProductCategory existing = ProductCategory.builder().id(id).name("Beverages").status(CategoryStatus.ACTIVE).build();

        when(productCategoryRepository.findById(id)).thenReturn(Optional.of(existing));
        when(productCategoryRepository.existsByNameIgnoreCaseAndIdNot("Snacks", id)).thenReturn(true);

        assertThatThrownBy(() -> productCategoryService.updateCategory(id, new CategoryRequestDTO("Snacks")))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.DUPLICATE_NAME);
            });

        verify(productCategoryRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateCategory_dataIntegrityViolation_throwsConflict() {
        Long id = 1L;
        ProductCategory existing = ProductCategory.builder().id(id).name("Beverages").status(CategoryStatus.ACTIVE).build();

        when(productCategoryRepository.findById(id)).thenReturn(Optional.of(existing));
        when(productCategoryRepository.existsByNameIgnoreCaseAndIdNot("Snacks", id)).thenReturn(false);
        when(productCategoryRepository.saveAndFlush(existing)).thenThrow(new DataIntegrityViolationException("duplicate key"));

        assertThatThrownBy(() -> productCategoryService.updateCategory(id, new CategoryRequestDTO("Snacks")))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.DUPLICATE_NAME);
            });
    }
}
