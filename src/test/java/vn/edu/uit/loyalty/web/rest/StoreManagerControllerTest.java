package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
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
import vn.edu.uit.loyalty.service.StoreManagerService;
import vn.edu.uit.loyalty.service.dto.request.AssignStoreManagerRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.CreateStoreManagerRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateAccountStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.AccountStatusResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.AssignStoreManagerResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreManagerResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreManagerResponseDTO.StoreSummaryDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class StoreManagerControllerTest {

    @Mock
    private StoreManagerService storeManagerService;

    @InjectMocks
    private StoreManagerController storeManagerController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(storeManagerController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    void classHasAdminPreAuthorizeAnnotation() {
        PreAuthorize annotation = StoreManagerController.class.getAnnotation(PreAuthorize.class);
        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEqualTo("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")");
    }

    @Test
    void getStoreManagers_DefaultParamsOnV1Endpoint_ReturnsPaginatedResponse() throws Exception {
        Instant createdAt = Instant.parse("2025-01-15T08:00:00Z");
        StoreManagerResponseDTO assigned = new StoreManagerResponseDTO(
            15L,
            "Pham Van D",
            "d@company.com",
            AccountStatus.ACTIVE,
            createdAt,
            new StoreSummaryDTO(1L, "Store ABC")
        );
        StoreManagerResponseDTO unassigned = new StoreManagerResponseDTO(
            16L,
            "Nguyen Thi E",
            "e@company.com",
            AccountStatus.LOCKED,
            createdAt,
            null
        );
        when(storeManagerService.getStoreManagers(null, null, null, 1, 20)).thenReturn(
            PageResponseDTO.of(List.of(assigned, unassigned), 1, 20, 2L, 1)
        );

        mockMvc
            .perform(get("/api/v1/store-managers"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").value(15))
            .andExpect(jsonPath("$.data[0].name").value("Pham Van D"))
            .andExpect(jsonPath("$.data[0].email").value("d@company.com"))
            .andExpect(jsonPath("$.data[0].status").value("ACTIVE"))
            .andExpect(jsonPath("$.data[0].createdAt").value("2025-01-15T08:00:00Z"))
            .andExpect(jsonPath("$.data[0].store.id").value(1))
            .andExpect(jsonPath("$.data[0].store.name").value("Store ABC"))
            .andExpect(jsonPath("$.data[1].id").value(16))
            .andExpect(jsonPath("$.data[1].status").value("LOCKED"))
            .andExpect(jsonPath("$.data[1].store").value(nullValue()))
            .andExpect(jsonPath("$.pagination.page").value(1))
            .andExpect(jsonPath("$.pagination.size").value(20))
            .andExpect(jsonPath("$.pagination.totalElements").value(2))
            .andExpect(jsonPath("$.pagination.totalPages").value(1));

        verify(storeManagerService).getStoreManagers(null, null, null, 1, 20);
    }

    @Test
    void getStoreManagers_AliasPath_Returns200() throws Exception {
        when(storeManagerService.getStoreManagers(null, null, null, 1, 20)).thenReturn(PageResponseDTO.of(List.of(), 1, 20, 0L, 0));

        mockMvc
            .perform(get("/api/store-managers"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isEmpty())
            .andExpect(jsonPath("$.pagination.page").value(1))
            .andExpect(jsonPath("$.pagination.size").value(20));

        verify(storeManagerService).getStoreManagers(null, null, null, 1, 20);
    }

    @Test
    void getStoreManagers_WithQueryParameters_DelegatesToService() throws Exception {
        when(storeManagerService.getStoreManagers("pham", Boolean.TRUE, "ACTIVE", 2, 10)).thenReturn(
            PageResponseDTO.of(List.of(), 2, 10, 0L, 0)
        );

        mockMvc
            .perform(
                get("/api/v1/store-managers")
                    .param("q", "pham")
                    .param("unassigned", "true")
                    .param("status", "ACTIVE")
                    .param("page", "2")
                    .param("size", "10")
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isEmpty())
            .andExpect(jsonPath("$.pagination.page").value(2))
            .andExpect(jsonPath("$.pagination.size").value(10));

        verify(storeManagerService).getStoreManagers("pham", Boolean.TRUE, "ACTIVE", 2, 10);
    }

    @Test
    void getStoreManagers_InvalidStatus_ReturnsBadRequest() throws Exception {
        when(storeManagerService.getStoreManagers(null, null, "BOGUS", 1, 20)).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_STATUS)
        );

        mockMvc
            .perform(get("/api/v1/store-managers").param("status", "BOGUS"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.INVALID_STATUS))
            .andExpect(jsonPath("$.error.message").value("Invalid status value"));
    }

    @Test
    void getStoreManager_AssignedOnV1Endpoint_Returns200() throws Exception {
        Instant createdAt = Instant.parse("2025-01-15T08:00:00Z");
        StoreManagerResponseDTO manager = new StoreManagerResponseDTO(
            15L,
            "Pham Van D",
            "d@company.com",
            AccountStatus.ACTIVE,
            createdAt,
            new StoreSummaryDTO(1L, "Store ABC")
        );
        when(storeManagerService.getStoreManager(15L)).thenReturn(manager);

        mockMvc
            .perform(get("/api/v1/store-managers/15"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(15))
            .andExpect(jsonPath("$.name").value("Pham Van D"))
            .andExpect(jsonPath("$.email").value("d@company.com"))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.createdAt").value("2025-01-15T08:00:00Z"))
            .andExpect(jsonPath("$.store.id").value(1))
            .andExpect(jsonPath("$.store.name").value("Store ABC"));

        verify(storeManagerService).getStoreManager(15L);
    }

    @Test
    void getStoreManager_UnassignedOnAliasPath_Returns200WithNullStore() throws Exception {
        Instant createdAt = Instant.parse("2025-02-20T09:30:00Z");
        StoreManagerResponseDTO manager = new StoreManagerResponseDTO(
            16L,
            "Nguyen Thi E",
            "e@company.com",
            AccountStatus.LOCKED,
            createdAt,
            null
        );
        when(storeManagerService.getStoreManager(16L)).thenReturn(manager);

        mockMvc
            .perform(get("/api/store-managers/16"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(16))
            .andExpect(jsonPath("$.status").value("LOCKED"))
            .andExpect(jsonPath("$.store").value(nullValue()));

        verify(storeManagerService).getStoreManager(16L);
    }

    @Test
    void getStoreManager_NotFound_Returns404NotFound() throws Exception {
        when(storeManagerService.getStoreManager(99L)).thenThrow(new ResourceNotFoundException("StoreManager", 99L));

        mockMvc
            .perform(get("/api/v1/store-managers/99"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.NOT_FOUND));
    }

    @Test
    void createStoreManager_ValidWithoutStoreOnV1Endpoint_Returns201() throws Exception {
        Instant createdAt = Instant.parse("2025-01-15T08:00:00Z");
        CreateStoreManagerRequestDTO request = new CreateStoreManagerRequestDTO("  Pham Van D  ", "  D@Company.com  ", "tempPass123", null);
        StoreManagerResponseDTO created = new StoreManagerResponseDTO(
            15L,
            "Pham Van D",
            "d@company.com",
            AccountStatus.ACTIVE,
            createdAt,
            null
        );
        when(storeManagerService.createStoreManager(any(CreateStoreManagerRequestDTO.class))).thenReturn(created);

        mockMvc
            .perform(
                post("/api/v1/store-managers").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(15))
            .andExpect(jsonPath("$.name").value("Pham Van D"))
            .andExpect(jsonPath("$.email").value("d@company.com"))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.createdAt").value("2025-01-15T08:00:00Z"))
            .andExpect(jsonPath("$.store").value(nullValue()));

        verify(storeManagerService).createStoreManager(
            new CreateStoreManagerRequestDTO("Pham Van D", "d@company.com", "tempPass123", null)
        );
    }

    @Test
    void createStoreManager_ValidWithStoreOnAliasPath_Returns201() throws Exception {
        Instant createdAt = Instant.parse("2025-01-15T08:00:00Z");
        CreateStoreManagerRequestDTO request = new CreateStoreManagerRequestDTO("Pham Van D", "d@company.com", "tempPass123", 1L);
        StoreManagerResponseDTO created = new StoreManagerResponseDTO(
            15L,
            "Pham Van D",
            "d@company.com",
            AccountStatus.ACTIVE,
            createdAt,
            new StoreSummaryDTO(1L, "Store ABC")
        );
        when(storeManagerService.createStoreManager(any(CreateStoreManagerRequestDTO.class))).thenReturn(created);

        mockMvc
            .perform(post("/api/store-managers").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(15))
            .andExpect(jsonPath("$.store.id").value(1))
            .andExpect(jsonPath("$.store.name").value("Store ABC"));

        verify(storeManagerService).createStoreManager(request);
    }

    @Test
    void createStoreManager_InvalidFields_Returns400ValidationError() throws Exception {
        CreateStoreManagerRequestDTO request = new CreateStoreManagerRequestDTO("A", "not-an-email", "short", null);

        mockMvc
            .perform(
                post("/api/v1/store-managers").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(storeManagerService);
    }

    @Test
    void createStoreManager_EmailExists_Returns409EmailExists() throws Exception {
        CreateStoreManagerRequestDTO request = new CreateStoreManagerRequestDTO("Pham Van D", "d@company.com", "tempPass123", null);
        when(storeManagerService.createStoreManager(any(CreateStoreManagerRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.EMAIL_EXISTS)
        );

        mockMvc
            .perform(
                post("/api/v1/store-managers").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.EMAIL_EXISTS));
    }

    @Test
    void createStoreManager_StoreNotFound_Returns404StoreNotFound() throws Exception {
        CreateStoreManagerRequestDTO request = new CreateStoreManagerRequestDTO("Pham Van D", "d@company.com", "tempPass123", 99L);
        when(storeManagerService.createStoreManager(any(CreateStoreManagerRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorConstants.STORE_NOT_FOUND)
        );

        mockMvc
            .perform(
                post("/api/v1/store-managers").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.STORE_NOT_FOUND));
    }

    @Test
    void createStoreManager_StoreAlreadyHasManager_Returns409StoreAlreadyHasManager() throws Exception {
        CreateStoreManagerRequestDTO request = new CreateStoreManagerRequestDTO("Pham Van D", "d@company.com", "tempPass123", 1L);
        when(storeManagerService.createStoreManager(any(CreateStoreManagerRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.STORE_ALREADY_HAS_MANAGER)
        );

        mockMvc
            .perform(
                post("/api/v1/store-managers").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.STORE_ALREADY_HAS_MANAGER));
    }

    @Test
    void updateStoreManagerStatus_LockOnV1Endpoint_Returns200() throws Exception {
        UpdateAccountStatusRequestDTO request = new UpdateAccountStatusRequestDTO(AccountStatus.LOCKED);
        when(storeManagerService.updateStoreManagerStatus(eq(15L), any(UpdateAccountStatusRequestDTO.class))).thenReturn(
            new AccountStatusResponseDTO(15L, AccountStatus.LOCKED)
        );

        mockMvc
            .perform(
                patch("/api/v1/store-managers/15/status")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(15))
            .andExpect(jsonPath("$.status").value("LOCKED"));

        verify(storeManagerService).updateStoreManagerStatus(15L, request);
    }

    @Test
    void updateStoreManagerStatus_UnlockOnAliasPath_Returns200() throws Exception {
        UpdateAccountStatusRequestDTO request = new UpdateAccountStatusRequestDTO(AccountStatus.ACTIVE);
        when(storeManagerService.updateStoreManagerStatus(eq(15L), any(UpdateAccountStatusRequestDTO.class))).thenReturn(
            new AccountStatusResponseDTO(15L, AccountStatus.ACTIVE)
        );

        mockMvc
            .perform(
                patch("/api/store-managers/15/status")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(15))
            .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(storeManagerService).updateStoreManagerStatus(15L, request);
    }

    @Test
    void updateStoreManagerStatus_MissingStatus_Returns400ValidationError() throws Exception {
        UpdateAccountStatusRequestDTO request = new UpdateAccountStatusRequestDTO(null);

        mockMvc
            .perform(
                patch("/api/v1/store-managers/15/status")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(storeManagerService);
    }

    @Test
    void updateStoreManagerStatus_InvalidEnumStatus_Returns400() throws Exception {
        mockMvc
            .perform(patch("/api/v1/store-managers/15/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"INACTIVE\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(storeManagerService);
    }

    @Test
    void updateStoreManagerStatus_ManagerNotFound_Returns404NotFound() throws Exception {
        UpdateAccountStatusRequestDTO request = new UpdateAccountStatusRequestDTO(AccountStatus.LOCKED);
        when(storeManagerService.updateStoreManagerStatus(eq(99L), any(UpdateAccountStatusRequestDTO.class))).thenThrow(
            new ResourceNotFoundException("StoreManager", 99L)
        );

        mockMvc
            .perform(
                patch("/api/v1/store-managers/99/status")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.NOT_FOUND));
    }

    @Test
    void updateStoreManagerStatus_StoreAlreadyHasManager_Returns409StoreAlreadyHasManager() throws Exception {
        UpdateAccountStatusRequestDTO request = new UpdateAccountStatusRequestDTO(AccountStatus.ACTIVE);
        when(storeManagerService.updateStoreManagerStatus(eq(15L), any(UpdateAccountStatusRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.STORE_ALREADY_HAS_MANAGER)
        );

        mockMvc
            .perform(
                patch("/api/v1/store-managers/15/status")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.STORE_ALREADY_HAS_MANAGER));
    }

    @Test
    void assignStoreManager_AssignOnV1Endpoint_Returns200() throws Exception {
        AssignStoreManagerRequestDTO request = new AssignStoreManagerRequestDTO(3L);
        when(storeManagerService.assignStoreManager(eq(15L), any(AssignStoreManagerRequestDTO.class))).thenReturn(
            new AssignStoreManagerResponseDTO(15L, 3L, "Manager assigned to store")
        );

        mockMvc
            .perform(
                patch("/api/v1/store-managers/15").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(15))
            .andExpect(jsonPath("$.storeId").value(3))
            .andExpect(jsonPath("$.message").value("Manager assigned to store"));

        verify(storeManagerService).assignStoreManager(15L, request);
    }

    @Test
    void assignStoreManager_UnassignOnAliasPath_Returns200WithNullStoreId() throws Exception {
        AssignStoreManagerRequestDTO request = new AssignStoreManagerRequestDTO(null);
        when(storeManagerService.assignStoreManager(eq(15L), any(AssignStoreManagerRequestDTO.class))).thenReturn(
            new AssignStoreManagerResponseDTO(15L, null, "Manager unassigned from store")
        );

        mockMvc
            .perform(
                patch("/api/store-managers/15").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(15))
            .andExpect(jsonPath("$.storeId").value(nullValue()))
            .andExpect(jsonPath("$.message").value("Manager unassigned from store"));

        verify(storeManagerService).assignStoreManager(15L, request);
    }

    @Test
    void assignStoreManager_ManagerNotFound_Returns404NotFound() throws Exception {
        AssignStoreManagerRequestDTO request = new AssignStoreManagerRequestDTO(3L);
        when(storeManagerService.assignStoreManager(eq(99L), any(AssignStoreManagerRequestDTO.class))).thenThrow(
            new ResourceNotFoundException("StoreManager", 99L)
        );

        mockMvc
            .perform(
                patch("/api/v1/store-managers/99").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.NOT_FOUND));
    }

    @Test
    void assignStoreManager_StoreNotFound_Returns404StoreNotFound() throws Exception {
        AssignStoreManagerRequestDTO request = new AssignStoreManagerRequestDTO(99L);
        when(storeManagerService.assignStoreManager(eq(15L), any(AssignStoreManagerRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorConstants.STORE_NOT_FOUND)
        );

        mockMvc
            .perform(
                patch("/api/v1/store-managers/15").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.STORE_NOT_FOUND));
    }

    @Test
    void assignStoreManager_StoreAlreadyHasManager_Returns409StoreAlreadyHasManager() throws Exception {
        AssignStoreManagerRequestDTO request = new AssignStoreManagerRequestDTO(3L);
        when(storeManagerService.assignStoreManager(eq(15L), any(AssignStoreManagerRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.STORE_ALREADY_HAS_MANAGER)
        );

        mockMvc
            .perform(
                patch("/api/v1/store-managers/15").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.STORE_ALREADY_HAS_MANAGER));
    }
}
