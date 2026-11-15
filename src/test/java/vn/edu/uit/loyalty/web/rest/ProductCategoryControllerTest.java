package vn.edu.uit.loyalty.web.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.enumeration.CategoryStatus;
import vn.edu.uit.loyalty.service.ProductCategoryService;
import vn.edu.uit.loyalty.service.dto.request.CategoryRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateCategoryStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.CategoryResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.CategoryStatusResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.DataResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class ProductCategoryControllerTest {

    @Mock
    private ProductCategoryService productCategoryService;

    @InjectMocks
    private ProductCategoryController productCategoryController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(productCategoryController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    void getAllCategories_v1_noStatus_returns200WithData() throws Exception {
        CategoryResponseDTO beverages = new CategoryResponseDTO(1L, "Beverages", CategoryStatus.ACTIVE);
        CategoryResponseDTO snacks = new CategoryResponseDTO(2L, "Snacks", CategoryStatus.ACTIVE);

        when(productCategoryService.getAllCategories(null)).thenReturn(DataResponseDTO.of(List.of(beverages, snacks)));

        mockMvc
            .perform(get("/api/v1/categories").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.data.length()").value(2))
            .andExpect(jsonPath("$.data[0].id").value(1))
            .andExpect(jsonPath("$.data[0].name").value("Beverages"))
            .andExpect(jsonPath("$.data[0].status").value("ACTIVE"))
            .andExpect(jsonPath("$.data[1].id").value(2))
            .andExpect(jsonPath("$.data[1].name").value("Snacks"))
            .andExpect(jsonPath("$.data[1].status").value("ACTIVE"));

        verify(productCategoryService).getAllCategories(null);
    }

    @Test
    void getAllCategories_withStatusParam_passesStatusAndReturns200() throws Exception {
        CategoryResponseDTO snacks = new CategoryResponseDTO(2L, "Snacks", CategoryStatus.INACTIVE);

        when(productCategoryService.getAllCategories("INACTIVE")).thenReturn(DataResponseDTO.of(List.of(snacks)));

        mockMvc
            .perform(get("/api/v1/categories").param("status", "INACTIVE").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(1))
            .andExpect(jsonPath("$.data[0].id").value(2))
            .andExpect(jsonPath("$.data[0].status").value("INACTIVE"));

        verify(productCategoryService).getAllCategories("INACTIVE");
    }

    @Test
    void getAllCategories_aliasPath_returns200() throws Exception {
        when(productCategoryService.getAllCategories(null)).thenReturn(DataResponseDTO.of(List.of()));

        mockMvc
            .perform(get("/api/categories").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray());

        verify(productCategoryService).getAllCategories(null);
    }

    @Test
    void getAllCategories_invalidStatus_returns400() throws Exception {
        when(productCategoryService.getAllCategories("INVALID")).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_STATUS)
        );

        mockMvc
            .perform(get("/api/v1/categories").param("status", "INVALID").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("INVALID_STATUS"))
            .andExpect(jsonPath("$.error.message").value("Invalid status value"));
    }

    @Test
    void createCategory_success_returns201() throws Exception {
        CategoryRequestDTO request = new CategoryRequestDTO("Electronics");
        CategoryResponseDTO created = new CategoryResponseDTO(3L, "Electronics", CategoryStatus.ACTIVE);

        when(productCategoryService.createCategory(any(CategoryRequestDTO.class))).thenReturn(created);

        mockMvc
            .perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(3))
            .andExpect(jsonPath("$.name").value("Electronics"))
            .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(productCategoryService).createCategory(any(CategoryRequestDTO.class));
    }

    @Test
    void createCategory_blankName_returns400ValidationError() throws Exception {
        CategoryRequestDTO request = new CategoryRequestDTO("   ");

        mockMvc
            .perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void createCategory_duplicateName_returns409() throws Exception {
        CategoryRequestDTO request = new CategoryRequestDTO("Beverages");

        when(productCategoryService.createCategory(any(CategoryRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_NAME)
        );

        mockMvc
            .perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("DUPLICATE_NAME"));
    }

    @Test
    void updateCategory_success_returns200() throws Exception {
        CategoryRequestDTO request = new CategoryRequestDTO("Drinks");
        CategoryResponseDTO updated = new CategoryResponseDTO(1L, "Drinks", CategoryStatus.ACTIVE);

        when(productCategoryService.updateCategory(eq(1L), any(CategoryRequestDTO.class))).thenReturn(updated);

        mockMvc
            .perform(put("/api/v1/categories/1").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.name").value("Drinks"))
            .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(productCategoryService).updateCategory(eq(1L), any(CategoryRequestDTO.class));
    }

    @Test
    void updateCategory_blankName_returns400ValidationError() throws Exception {
        CategoryRequestDTO request = new CategoryRequestDTO("");

        mockMvc
            .perform(put("/api/v1/categories/1").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void updateCategory_notFound_returns404() throws Exception {
        CategoryRequestDTO request = new CategoryRequestDTO("Drinks");

        when(productCategoryService.updateCategory(eq(99L), any(CategoryRequestDTO.class))).thenThrow(
            new ResourceNotFoundException("ProductCategory", 99L)
        );

        mockMvc
            .perform(put("/api/v1/categories/99").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void updateCategory_duplicateName_returns409() throws Exception {
        CategoryRequestDTO request = new CategoryRequestDTO("Snacks");

        when(productCategoryService.updateCategory(eq(1L), any(CategoryRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_NAME)
        );

        mockMvc
            .perform(put("/api/v1/categories/1").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("DUPLICATE_NAME"));
    }

    @Test
    void updateCategoryStatus_success_returns200() throws Exception {
        UpdateCategoryStatusRequestDTO request = new UpdateCategoryStatusRequestDTO(CategoryStatus.INACTIVE, true);
        CategoryStatusResponseDTO response = new CategoryStatusResponseDTO(2L, CategoryStatus.INACTIVE);

        when(productCategoryService.updateCategoryStatus(eq(2L), any(UpdateCategoryStatusRequestDTO.class))).thenReturn(response);

        mockMvc
            .perform(
                patch("/api/v1/categories/2/status")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(2))
            .andExpect(jsonPath("$.status").value("INACTIVE"));

        verify(productCategoryService).updateCategoryStatus(eq(2L), any(UpdateCategoryStatusRequestDTO.class));
    }

    @Test
    void updateCategoryStatus_missingStatus_returns400ValidationError() throws Exception {
        UpdateCategoryStatusRequestDTO request = new UpdateCategoryStatusRequestDTO(null, false);

        mockMvc
            .perform(
                patch("/api/v1/categories/2/status")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void updateCategoryStatus_notFound_returns404() throws Exception {
        UpdateCategoryStatusRequestDTO request = new UpdateCategoryStatusRequestDTO(CategoryStatus.INACTIVE, false);

        when(productCategoryService.updateCategoryStatus(eq(99L), any(UpdateCategoryStatusRequestDTO.class))).thenThrow(
            new ResourceNotFoundException("ProductCategory", 99L)
        );

        mockMvc
            .perform(
                patch("/api/v1/categories/99/status")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void updateCategoryStatus_confirmationRequired_returns409WithActiveRules() throws Exception {
        UpdateCategoryStatusRequestDTO request = new UpdateCategoryStatusRequestDTO(CategoryStatus.INACTIVE, false);

        ResponseStatusException ex = new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.CONFIRMATION_REQUIRED);
        ex.getBody().setProperty("activeRules", List.of("Happy Hour Beverages"));

        when(productCategoryService.updateCategoryStatus(eq(1L), any(UpdateCategoryStatusRequestDTO.class))).thenThrow(ex);

        mockMvc
            .perform(
                patch("/api/v1/categories/1/status")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("CONFIRMATION_REQUIRED"))
            .andExpect(jsonPath("$.error.details[0].activeRules[0]").value("Happy Hour Beverages"));
    }
}
