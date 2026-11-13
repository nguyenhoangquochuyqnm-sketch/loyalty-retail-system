package vn.edu.uit.loyalty.web.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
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
import vn.edu.uit.loyalty.domain.enumeration.ProductStatus;
import vn.edu.uit.loyalty.service.ProductService;
import vn.edu.uit.loyalty.service.dto.request.ProductRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.ProductResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    @Mock
    private ProductService productService;

    @InjectMocks
    private ProductController productController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(productController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    void createProduct_v1_success_returns201() throws Exception {
        ProductRequestDTO request = new ProductRequestDTO("PRD-001", "Premium Coffee", new BigDecimal("50000"), 5L);
        ProductResponseDTO created = new ProductResponseDTO(
            101L,
            "PRD-001",
            "Premium Coffee",
            new BigDecimal("50000"),
            5L,
            "Beverages",
            ProductStatus.ACTIVE
        );

        when(productService.createProduct(any(ProductRequestDTO.class))).thenReturn(created);

        mockMvc
            .perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(101))
            .andExpect(jsonPath("$.code").value("PRD-001"))
            .andExpect(jsonPath("$.name").value("Premium Coffee"))
            .andExpect(jsonPath("$.price").value(50000))
            .andExpect(jsonPath("$.categoryId").value(5))
            .andExpect(jsonPath("$.categoryName").value("Beverages"))
            .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(productService).createProduct(any(ProductRequestDTO.class));
    }

    @Test
    void createProduct_aliasPath_success_returns201() throws Exception {
        ProductRequestDTO request = new ProductRequestDTO("PRD-001", "Premium Coffee", new BigDecimal("50000"), 5L);
        ProductResponseDTO created = new ProductResponseDTO(
            101L,
            "PRD-001",
            "Premium Coffee",
            new BigDecimal("50000"),
            5L,
            "Beverages",
            ProductStatus.ACTIVE
        );

        when(productService.createProduct(any(ProductRequestDTO.class))).thenReturn(created);

        mockMvc
            .perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(101));

        verify(productService).createProduct(any(ProductRequestDTO.class));
    }

    @Test
    void createProduct_blankCode_returns400ValidationError() throws Exception {
        ProductRequestDTO request = new ProductRequestDTO("   ", "Premium Coffee", new BigDecimal("50000"), 5L);

        mockMvc
            .perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        verifyNoInteractions(productService);
    }

    @Test
    void createProduct_nonPositivePrice_returns400ValidationError() throws Exception {
        ProductRequestDTO request = new ProductRequestDTO("PRD-001", "Premium Coffee", BigDecimal.ZERO, 5L);

        mockMvc
            .perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        verifyNoInteractions(productService);
    }

    @Test
    void createProduct_missingCategoryId_returns400ValidationError() throws Exception {
        ProductRequestDTO request = new ProductRequestDTO("PRD-001", "Premium Coffee", new BigDecimal("50000"), null);

        mockMvc
            .perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        verifyNoInteractions(productService);
    }

    @Test
    void createProduct_duplicateCode_returns409() throws Exception {
        ProductRequestDTO request = new ProductRequestDTO("PRD-001", "Premium Coffee", new BigDecimal("50000"), 5L);

        when(productService.createProduct(any(ProductRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_CODE)
        );

        mockMvc
            .perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("DUPLICATE_CODE"))
            .andExpect(jsonPath("$.error.message").value("Product code already exists"));
    }

    @Test
    void createProduct_invalidCategory_returns400() throws Exception {
        ProductRequestDTO request = new ProductRequestDTO("PRD-001", "Premium Coffee", new BigDecimal("50000"), 99L);

        when(productService.createProduct(any(ProductRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR)
        );

        mockMvc
            .perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }
}
