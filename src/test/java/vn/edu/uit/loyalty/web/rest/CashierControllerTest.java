package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.CashierService;
import vn.edu.uit.loyalty.service.dto.response.CashierResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;

@ExtendWith(MockitoExtension.class)
class CashierControllerTest {

    @Mock
    private CashierService cashierService;

    @InjectMocks
    private CashierController cashierController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(cashierController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
    }

    @Test
    void classHasStoreManagerPreAuthorizeAnnotation() {
        PreAuthorize annotation = CashierController.class.getAnnotation(PreAuthorize.class);
        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEqualTo("hasAuthority(\"" + AuthoritiesConstants.STORE_MANAGER + "\")");
    }

    @Test
    void getCashiers_DefaultParamsOnV1Endpoint_ReturnsPaginatedResponse() throws Exception {
        Instant createdAt = Instant.parse("2026-06-15T09:00:00Z");
        CashierResponseDTO cashier = new CashierResponseDTO(20L, "Tran Van B", "b@store.com", AccountStatus.ACTIVE, createdAt);
        when(cashierService.getCashiers(1, 20)).thenReturn(PageResponseDTO.of(List.of(cashier), 1, 20, 1L, 1));

        mockMvc
            .perform(get("/api/v1/cashiers"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").value(20))
            .andExpect(jsonPath("$.data[0].name").value("Tran Van B"))
            .andExpect(jsonPath("$.data[0].email").value("b@store.com"))
            .andExpect(jsonPath("$.data[0].status").value("ACTIVE"))
            .andExpect(jsonPath("$.data[0].createdAt").value("2026-06-15T09:00:00Z"))
            .andExpect(jsonPath("$.pagination.page").value(1))
            .andExpect(jsonPath("$.pagination.size").value(20))
            .andExpect(jsonPath("$.pagination.totalElements").value(1))
            .andExpect(jsonPath("$.pagination.totalPages").value(1));

        verify(cashierService).getCashiers(1, 20);
    }

    @Test
    void getCashiers_AliasPath_Returns200() throws Exception {
        when(cashierService.getCashiers(1, 20)).thenReturn(PageResponseDTO.of(List.of(), 1, 20, 0L, 0));

        mockMvc
            .perform(get("/api/cashiers"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isEmpty())
            .andExpect(jsonPath("$.pagination.page").value(1))
            .andExpect(jsonPath("$.pagination.size").value(20));

        verify(cashierService).getCashiers(1, 20);
    }

    @Test
    void getCashiers_WithPaginationParams_DelegatesToService() throws Exception {
        when(cashierService.getCashiers(2, 10)).thenReturn(PageResponseDTO.of(List.of(), 2, 10, 0L, 0));

        mockMvc
            .perform(get("/api/v1/cashiers").param("page", "2").param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isEmpty())
            .andExpect(jsonPath("$.pagination.page").value(2))
            .andExpect(jsonPath("$.pagination.size").value(10));

        verify(cashierService).getCashiers(2, 10);
    }

    @Test
    void getCashiers_MissingStoreId_Returns403MissingStoreId() throws Exception {
        when(cashierService.getCashiers(1, 20)).thenThrow(
            new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.MISSING_STORE_ID)
        );

        mockMvc
            .perform(get("/api/v1/cashiers"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.MISSING_STORE_ID));
    }

    @Test
    void getCashiers_StoreInactive_Returns403StoreInactive() throws Exception {
        when(cashierService.getCashiers(1, 20)).thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.STORE_INACTIVE));

        mockMvc
            .perform(get("/api/v1/cashiers"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.STORE_INACTIVE));
    }
}
