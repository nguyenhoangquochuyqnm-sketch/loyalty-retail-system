package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.CashierService;
import vn.edu.uit.loyalty.service.dto.request.CreateCashierRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateAccountStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateCashierRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.AccountStatusResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.CashierResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class CashierControllerTest {

    @Mock
    private CashierService cashierService;

    @InjectMocks
    private CashierController cashierController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(cashierController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
        objectMapper = new ObjectMapper();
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

    @Test
    void createCashier_ValidOnV1Endpoint_Returns201WithoutCreatedAt() throws Exception {
        CreateCashierRequestDTO request = new CreateCashierRequestDTO("  Le Thi C  ", "  C@Store.com  ", "tempPass123");
        CashierResponseDTO created = new CashierResponseDTO(25L, "Le Thi C", "c@store.com", AccountStatus.ACTIVE, null);
        when(cashierService.createCashier(any(CreateCashierRequestDTO.class))).thenReturn(created);

        mockMvc
            .perform(post("/api/v1/cashiers").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(25))
            .andExpect(jsonPath("$.name").value("Le Thi C"))
            .andExpect(jsonPath("$.email").value("c@store.com"))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.createdAt").doesNotExist());

        verify(cashierService).createCashier(new CreateCashierRequestDTO("Le Thi C", "c@store.com", "tempPass123"));
    }

    @Test
    void createCashier_ValidOnAliasPath_Returns201() throws Exception {
        CreateCashierRequestDTO request = new CreateCashierRequestDTO("Le Thi C", "c@store.com", "tempPass123");
        CashierResponseDTO created = new CashierResponseDTO(25L, "Le Thi C", "c@store.com", AccountStatus.ACTIVE, null);
        when(cashierService.createCashier(any(CreateCashierRequestDTO.class))).thenReturn(created);

        mockMvc
            .perform(post("/api/cashiers").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(25))
            .andExpect(jsonPath("$.name").value("Le Thi C"))
            .andExpect(jsonPath("$.email").value("c@store.com"))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.createdAt").doesNotExist());

        verify(cashierService).createCashier(request);
    }

    @Test
    void createCashier_InvalidFields_Returns400ValidationError() throws Exception {
        CreateCashierRequestDTO request = new CreateCashierRequestDTO("A", "not-an-email", "short");

        mockMvc
            .perform(post("/api/v1/cashiers").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(cashierService);
    }

    @Test
    void createCashier_BlankFields_Returns400ValidationError() throws Exception {
        CreateCashierRequestDTO request = new CreateCashierRequestDTO("   ", "   ", "        ");

        mockMvc
            .perform(post("/api/v1/cashiers").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(cashierService);
    }

    @Test
    void createCashier_EmailExists_Returns409EmailExists() throws Exception {
        CreateCashierRequestDTO request = new CreateCashierRequestDTO("Le Thi C", "c@store.com", "tempPass123");
        when(cashierService.createCashier(any(CreateCashierRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.EMAIL_EXISTS)
        );

        mockMvc
            .perform(post("/api/v1/cashiers").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.EMAIL_EXISTS));
    }

    @Test
    void createCashier_MissingStoreId_Returns403MissingStoreId() throws Exception {
        CreateCashierRequestDTO request = new CreateCashierRequestDTO("Le Thi C", "c@store.com", "tempPass123");
        when(cashierService.createCashier(any(CreateCashierRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.MISSING_STORE_ID)
        );

        mockMvc
            .perform(post("/api/v1/cashiers").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.MISSING_STORE_ID));
    }

    @Test
    void createCashier_StoreInactive_Returns403StoreInactive() throws Exception {
        CreateCashierRequestDTO request = new CreateCashierRequestDTO("Le Thi C", "c@store.com", "tempPass123");
        when(cashierService.createCashier(any(CreateCashierRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.STORE_INACTIVE)
        );

        mockMvc
            .perform(post("/api/v1/cashiers").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.STORE_INACTIVE));
    }

    @Test
    void updateCashier_ValidOnV1Endpoint_Returns200() throws Exception {
        Instant createdAt = Instant.parse("2026-06-15T09:00:00Z");
        UpdateCashierRequestDTO request = new UpdateCashierRequestDTO("  Le Thi C  ");
        CashierResponseDTO updated = new CashierResponseDTO(20L, "Le Thi C", "b@store.com", AccountStatus.ACTIVE, createdAt);
        when(cashierService.updateCashier(eq(20L), any(UpdateCashierRequestDTO.class))).thenReturn(updated);

        mockMvc
            .perform(patch("/api/v1/cashiers/20").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(20))
            .andExpect(jsonPath("$.name").value("Le Thi C"))
            .andExpect(jsonPath("$.email").value("b@store.com"))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.createdAt").value("2026-06-15T09:00:00Z"));

        verify(cashierService).updateCashier(20L, new UpdateCashierRequestDTO("Le Thi C"));
    }

    @Test
    void updateCashier_ValidOnAliasPath_Returns200() throws Exception {
        Instant createdAt = Instant.parse("2026-06-15T09:00:00Z");
        UpdateCashierRequestDTO request = new UpdateCashierRequestDTO("Le Thi C");
        CashierResponseDTO updated = new CashierResponseDTO(20L, "Le Thi C", "b@store.com", AccountStatus.ACTIVE, createdAt);
        when(cashierService.updateCashier(eq(20L), any(UpdateCashierRequestDTO.class))).thenReturn(updated);

        mockMvc
            .perform(patch("/api/cashiers/20").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(20))
            .andExpect(jsonPath("$.name").value("Le Thi C"));

        verify(cashierService).updateCashier(20L, request);
    }

    @Test
    void updateCashier_InvalidName_Returns400ValidationError() throws Exception {
        UpdateCashierRequestDTO request = new UpdateCashierRequestDTO("A");

        mockMvc
            .perform(patch("/api/v1/cashiers/20").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(cashierService);
    }

    @Test
    void updateCashier_BlankName_Returns400ValidationError() throws Exception {
        UpdateCashierRequestDTO request = new UpdateCashierRequestDTO("   ");

        mockMvc
            .perform(patch("/api/v1/cashiers/20").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(cashierService);
    }

    @Test
    void updateCashier_NotFound_Returns404NotFound() throws Exception {
        UpdateCashierRequestDTO request = new UpdateCashierRequestDTO("Le Thi C");
        when(cashierService.updateCashier(eq(99L), any(UpdateCashierRequestDTO.class))).thenThrow(
            new ResourceNotFoundException("Cashier", 99L)
        );

        mockMvc
            .perform(patch("/api/v1/cashiers/99").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.NOT_FOUND));
    }

    @Test
    void updateCashier_CrossStore_Returns403Forbidden() throws Exception {
        UpdateCashierRequestDTO request = new UpdateCashierRequestDTO("Le Thi C");
        when(cashierService.updateCashier(eq(20L), any(UpdateCashierRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.FORBIDDEN)
        );

        mockMvc
            .perform(patch("/api/v1/cashiers/20").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.FORBIDDEN));
    }

    @Test
    void updateCashierStatus_LockOnV1Endpoint_Returns200() throws Exception {
        UpdateAccountStatusRequestDTO request = new UpdateAccountStatusRequestDTO(AccountStatus.LOCKED);
        when(cashierService.updateCashierStatus(eq(20L), any(UpdateAccountStatusRequestDTO.class))).thenReturn(
            new AccountStatusResponseDTO(20L, AccountStatus.LOCKED)
        );

        mockMvc
            .perform(
                patch("/api/v1/cashiers/20/status")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(20))
            .andExpect(jsonPath("$.status").value("LOCKED"));

        verify(cashierService).updateCashierStatus(20L, request);
    }

    @Test
    void updateCashierStatus_UnlockOnAliasPath_Returns200() throws Exception {
        UpdateAccountStatusRequestDTO request = new UpdateAccountStatusRequestDTO(AccountStatus.ACTIVE);
        when(cashierService.updateCashierStatus(eq(20L), any(UpdateAccountStatusRequestDTO.class))).thenReturn(
            new AccountStatusResponseDTO(20L, AccountStatus.ACTIVE)
        );

        mockMvc
            .perform(
                patch("/api/cashiers/20/status").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(20))
            .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(cashierService).updateCashierStatus(20L, request);
    }

    @Test
    void updateCashierStatus_MissingStatus_Returns400ValidationError() throws Exception {
        UpdateAccountStatusRequestDTO request = new UpdateAccountStatusRequestDTO(null);

        mockMvc
            .perform(
                patch("/api/v1/cashiers/20/status")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(cashierService);
    }

    @Test
    void updateCashierStatus_InvalidEnumStatus_Returns400ValidationError() throws Exception {
        mockMvc
            .perform(patch("/api/v1/cashiers/20/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"INACTIVE\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(cashierService);
    }

    @Test
    void updateCashierStatus_NotFound_Returns404NotFound() throws Exception {
        UpdateAccountStatusRequestDTO request = new UpdateAccountStatusRequestDTO(AccountStatus.LOCKED);
        when(cashierService.updateCashierStatus(eq(99L), any(UpdateAccountStatusRequestDTO.class))).thenThrow(
            new ResourceNotFoundException("Cashier", 99L)
        );

        mockMvc
            .perform(
                patch("/api/v1/cashiers/99/status")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.NOT_FOUND));
    }

    @Test
    void updateCashierStatus_CrossStore_Returns403Forbidden() throws Exception {
        UpdateAccountStatusRequestDTO request = new UpdateAccountStatusRequestDTO(AccountStatus.LOCKED);
        when(cashierService.updateCashierStatus(eq(20L), any(UpdateAccountStatusRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.FORBIDDEN)
        );

        mockMvc
            .perform(
                patch("/api/v1/cashiers/20/status")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.FORBIDDEN));
    }

    @Test
    void deleteCashier_ValidOnV1Endpoint_Returns204() throws Exception {
        doNothing().when(cashierService).deleteCashier(20L);

        mockMvc.perform(delete("/api/v1/cashiers/20")).andExpect(status().isNoContent());

        verify(cashierService).deleteCashier(20L);
    }

    @Test
    void deleteCashier_ValidOnAliasPath_Returns204() throws Exception {
        doNothing().when(cashierService).deleteCashier(20L);

        mockMvc.perform(delete("/api/cashiers/20")).andExpect(status().isNoContent());

        verify(cashierService).deleteCashier(20L);
    }

    @Test
    void deleteCashier_NotFound_Returns404NotFound() throws Exception {
        doThrow(new ResourceNotFoundException("Cashier", 99L)).when(cashierService).deleteCashier(99L);

        mockMvc
            .perform(delete("/api/v1/cashiers/99"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.NOT_FOUND));
    }

    @Test
    void deleteCashier_CrossStore_Returns403Forbidden() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.FORBIDDEN)).when(cashierService).deleteCashier(20L);

        mockMvc
            .perform(delete("/api/v1/cashiers/20"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.FORBIDDEN));
    }

    @Test
    void deleteCashier_HasTransactionHistory_Returns409HasTransactionHistory() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.HAS_TRANSACTION_HISTORY))
            .when(cashierService)
            .deleteCashier(20L);

        mockMvc
            .perform(delete("/api/v1/cashiers/20"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.HAS_TRANSACTION_HISTORY));
    }

    @Test
    void deleteCashier_MissingStoreId_Returns403MissingStoreId() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.MISSING_STORE_ID)).when(cashierService).deleteCashier(20L);

        mockMvc
            .perform(delete("/api/v1/cashiers/20"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.MISSING_STORE_ID));
    }

    @Test
    void deleteCashier_StoreInactive_Returns403StoreInactive() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.STORE_INACTIVE)).when(cashierService).deleteCashier(20L);

        mockMvc
            .perform(delete("/api/v1/cashiers/20"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.STORE_INACTIVE));
    }
}
