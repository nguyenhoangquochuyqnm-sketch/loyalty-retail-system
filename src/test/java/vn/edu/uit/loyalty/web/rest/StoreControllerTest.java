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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.StoreService;
import vn.edu.uit.loyalty.service.dto.request.CreateStoreRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateStoreRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateStoreStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreListItemResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreListItemResponseDTO.ManagerSummaryDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreStatusResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class StoreControllerTest {

    @Mock
    private StoreService storeService;

    @InjectMocks
    private StoreController storeController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(storeController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    void classHasAdminPreAuthorizeAnnotation() {
        PreAuthorize annotation = StoreController.class.getAnnotation(PreAuthorize.class);
        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEqualTo("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")");
    }

    @Test
    void getStores_DefaultParamsOnV1Endpoint_ReturnsPaginatedResponse() throws Exception {
        Instant createdAt = Instant.parse("2026-01-15T08:00:00Z");
        StoreListItemResponseDTO item = new StoreListItemResponseDTO(
            1L,
            "District 1 Flagship",
            "123 Le Loi",
            "0901234567",
            StoreStatus.ACTIVE,
            new ManagerSummaryDTO(10L, "Nguyen Van A", "managera@store.vn"),
            3L,
            createdAt
        );
        when(storeService.getStores(null, null, 1, 20)).thenReturn(PageResponseDTO.of(List.of(item), 1, 20, 1L, 1));

        mockMvc
            .perform(get("/api/v1/stores"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").value(1))
            .andExpect(jsonPath("$.data[0].name").value("District 1 Flagship"))
            .andExpect(jsonPath("$.data[0].address").value("123 Le Loi"))
            .andExpect(jsonPath("$.data[0].phone").value("0901234567"))
            .andExpect(jsonPath("$.data[0].status").value("ACTIVE"))
            .andExpect(jsonPath("$.data[0].manager.id").value(10))
            .andExpect(jsonPath("$.data[0].manager.name").value("Nguyen Van A"))
            .andExpect(jsonPath("$.data[0].manager.email").value("managera@store.vn"))
            .andExpect(jsonPath("$.data[0].cashierCount").value(3))
            .andExpect(jsonPath("$.data[0].createdAt").value("2026-01-15T08:00:00Z"))
            .andExpect(jsonPath("$.pagination.page").value(1))
            .andExpect(jsonPath("$.pagination.size").value(20))
            .andExpect(jsonPath("$.pagination.totalElements").value(1))
            .andExpect(jsonPath("$.pagination.totalPages").value(1));

        verify(storeService).getStores(null, null, 1, 20);
    }

    @Test
    void getStores_AliasPathWithUnassignedManager_ReturnsNullManager() throws Exception {
        Instant createdAt = Instant.parse("2026-02-01T10:30:00Z");
        StoreListItemResponseDTO item = new StoreListItemResponseDTO(
            2L,
            "District 7 Store",
            null,
            null,
            StoreStatus.INACTIVE,
            null,
            0L,
            createdAt
        );
        when(storeService.getStores(null, null, 1, 20)).thenReturn(PageResponseDTO.of(List.of(item), 1, 20, 1L, 1));

        mockMvc
            .perform(get("/api/stores"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").value(2))
            .andExpect(jsonPath("$.data[0].address").value(nullValue()))
            .andExpect(jsonPath("$.data[0].phone").value(nullValue()))
            .andExpect(jsonPath("$.data[0].status").value("INACTIVE"))
            .andExpect(jsonPath("$.data[0].manager").value(nullValue()))
            .andExpect(jsonPath("$.data[0].cashierCount").value(0));

        verify(storeService).getStores(null, null, 1, 20);
    }

    @Test
    void getStores_WithQueryParameters_DelegatesToService() throws Exception {
        when(storeService.getStores(Boolean.TRUE, "ACTIVE", 2, 10)).thenReturn(PageResponseDTO.of(List.of(), 2, 10, 0L, 0));

        mockMvc
            .perform(get("/api/v1/stores").param("hasManager", "true").param("status", "ACTIVE").param("page", "2").param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isEmpty())
            .andExpect(jsonPath("$.pagination.page").value(2))
            .andExpect(jsonPath("$.pagination.size").value(10));

        verify(storeService).getStores(Boolean.TRUE, "ACTIVE", 2, 10);
    }

    @Test
    void getStores_InvalidStatus_ReturnsBadRequest() throws Exception {
        when(storeService.getStores(null, "BOGUS", 1, 20)).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_STATUS)
        );

        mockMvc
            .perform(get("/api/v1/stores").param("status", "BOGUS"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.INVALID_STATUS));
    }

    @Test
    void createStore_ValidWithoutManagerOnV1Endpoint_Returns201() throws Exception {
        Instant createdAt = Instant.parse("2026-10-06T09:18:00Z");
        CreateStoreRequestDTO request = new CreateStoreRequestDTO("  Store XYZ  ", "  123 Le Loi, Q1, HCM  ", " 028-1234-5678 ", null);
        StoreResponseDTO created = new StoreResponseDTO(
            5L,
            "Store XYZ",
            "123 Le Loi, Q1, HCM",
            "028-1234-5678",
            StoreStatus.ACTIVE,
            createdAt
        );
        when(storeService.createStore(any(CreateStoreRequestDTO.class))).thenReturn(created);

        mockMvc
            .perform(post("/api/v1/stores").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(5))
            .andExpect(jsonPath("$.name").value("Store XYZ"))
            .andExpect(jsonPath("$.address").value("123 Le Loi, Q1, HCM"))
            .andExpect(jsonPath("$.phone").value("028-1234-5678"))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.createdAt").value("2026-10-06T09:18:00Z"));

        verify(storeService).createStore(new CreateStoreRequestDTO("Store XYZ", "123 Le Loi, Q1, HCM", "028-1234-5678", null));
    }

    @Test
    void createStore_ValidWithManagerOnAliasPath_Returns201() throws Exception {
        Instant createdAt = Instant.parse("2026-10-06T09:18:00Z");
        CreateStoreRequestDTO request = new CreateStoreRequestDTO("Store XYZ", "123 Le Loi, Q1, HCM", "028-1234-5678", 15L);
        StoreResponseDTO created = new StoreResponseDTO(
            5L,
            "Store XYZ",
            "123 Le Loi, Q1, HCM",
            "028-1234-5678",
            StoreStatus.ACTIVE,
            createdAt
        );
        when(storeService.createStore(any(CreateStoreRequestDTO.class))).thenReturn(created);

        mockMvc
            .perform(post("/api/stores").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(5));

        verify(storeService).createStore(request);
    }

    @Test
    void createStore_BlankRequiredFields_Returns400ValidationError() throws Exception {
        CreateStoreRequestDTO request = new CreateStoreRequestDTO("   ", "", null, null);

        mockMvc
            .perform(post("/api/v1/stores").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(storeService);
    }

    @Test
    void createStore_PhoneExceedsMaxLength_Returns400ValidationError() throws Exception {
        CreateStoreRequestDTO request = new CreateStoreRequestDTO("Store XYZ", "123 Le Loi", "0".repeat(51), null);

        mockMvc
            .perform(post("/api/v1/stores").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(storeService);
    }

    @Test
    void createStore_DuplicateName_Returns409DuplicateName() throws Exception {
        CreateStoreRequestDTO request = new CreateStoreRequestDTO("Store XYZ", "123 Le Loi", "028-1234-5678", null);
        when(storeService.createStore(any(CreateStoreRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_NAME)
        );

        mockMvc
            .perform(post("/api/v1/stores").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.DUPLICATE_NAME));
    }

    @Test
    void createStore_ManagerNotFound_Returns404ManagerNotFound() throws Exception {
        CreateStoreRequestDTO request = new CreateStoreRequestDTO("Store XYZ", "123 Le Loi", "028-1234-5678", 99L);
        when(storeService.createStore(any(CreateStoreRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorConstants.MANAGER_NOT_FOUND)
        );

        mockMvc
            .perform(post("/api/v1/stores").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.MANAGER_NOT_FOUND));
    }

    @Test
    void createStore_ManagerAlreadyAssigned_Returns409ManagerAlreadyAssigned() throws Exception {
        CreateStoreRequestDTO request = new CreateStoreRequestDTO("Store XYZ", "123 Le Loi", "028-1234-5678", 15L);
        when(storeService.createStore(any(CreateStoreRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.MANAGER_ALREADY_ASSIGNED)
        );

        mockMvc
            .perform(post("/api/v1/stores").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.MANAGER_ALREADY_ASSIGNED));
    }

    @Test
    void updateStore_ValidOnV1Endpoint_Returns200() throws Exception {
        Instant createdAt = Instant.parse("2026-10-06T09:18:00Z");
        UpdateStoreRequestDTO request = new UpdateStoreRequestDTO("  Store XYZ Updated  ", "  456 Nguyen Hue  ", " 028-9999-8888 ");
        StoreResponseDTO updated = new StoreResponseDTO(
            5L,
            "Store XYZ Updated",
            "456 Nguyen Hue",
            "028-9999-8888",
            StoreStatus.ACTIVE,
            createdAt
        );
        when(storeService.updateStore(eq(5L), any(UpdateStoreRequestDTO.class))).thenReturn(updated);

        mockMvc
            .perform(put("/api/v1/stores/5").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(5))
            .andExpect(jsonPath("$.name").value("Store XYZ Updated"))
            .andExpect(jsonPath("$.address").value("456 Nguyen Hue"))
            .andExpect(jsonPath("$.phone").value("028-9999-8888"))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.createdAt").value("2026-10-06T09:18:00Z"));

        verify(storeService).updateStore(5L, new UpdateStoreRequestDTO("Store XYZ Updated", "456 Nguyen Hue", "028-9999-8888"));
    }

    @Test
    void updateStore_ValidOnAliasPath_Returns200() throws Exception {
        Instant createdAt = Instant.parse("2026-10-06T09:18:00Z");
        UpdateStoreRequestDTO request = new UpdateStoreRequestDTO("Store XYZ Updated", "456 Nguyen Hue", "028-9999-8888");
        StoreResponseDTO updated = new StoreResponseDTO(
            5L,
            "Store XYZ Updated",
            "456 Nguyen Hue",
            "028-9999-8888",
            StoreStatus.ACTIVE,
            createdAt
        );
        when(storeService.updateStore(eq(5L), any(UpdateStoreRequestDTO.class))).thenReturn(updated);

        mockMvc
            .perform(put("/api/stores/5").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(5));

        verify(storeService).updateStore(5L, request);
    }

    @Test
    void updateStore_BlankRequiredFields_Returns400ValidationError() throws Exception {
        UpdateStoreRequestDTO request = new UpdateStoreRequestDTO("   ", "", null);

        mockMvc
            .perform(put("/api/v1/stores/5").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(storeService);
    }

    @Test
    void updateStore_PhoneExceedsMaxLength_Returns400ValidationError() throws Exception {
        UpdateStoreRequestDTO request = new UpdateStoreRequestDTO("Store XYZ", "456 Nguyen Hue", "0".repeat(51));

        mockMvc
            .perform(put("/api/v1/stores/5").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(storeService);
    }

    @Test
    void updateStore_StoreNotFound_Returns404NotFound() throws Exception {
        UpdateStoreRequestDTO request = new UpdateStoreRequestDTO("Store XYZ", "456 Nguyen Hue", "028-9999-8888");
        when(storeService.updateStore(eq(99L), any(UpdateStoreRequestDTO.class))).thenThrow(new ResourceNotFoundException("Store", 99L));

        mockMvc
            .perform(put("/api/v1/stores/99").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.NOT_FOUND));
    }

    @Test
    void updateStore_DuplicateName_Returns409DuplicateName() throws Exception {
        UpdateStoreRequestDTO request = new UpdateStoreRequestDTO("Existing Store", "456 Nguyen Hue", "028-9999-8888");
        when(storeService.updateStore(eq(5L), any(UpdateStoreRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_NAME)
        );

        mockMvc
            .perform(put("/api/v1/stores/5").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.DUPLICATE_NAME));
    }

    @Test
    void updateStoreStatus_ValidOnV1Endpoint_Returns200() throws Exception {
        UpdateStoreStatusRequestDTO request = new UpdateStoreStatusRequestDTO(StoreStatus.INACTIVE, true);
        when(storeService.updateStoreStatus(eq(5L), any(UpdateStoreStatusRequestDTO.class))).thenReturn(
            new StoreStatusResponseDTO(5L, StoreStatus.INACTIVE)
        );

        mockMvc
            .perform(
                patch("/api/v1/stores/5/status").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(5))
            .andExpect(jsonPath("$.status").value("INACTIVE"));

        verify(storeService).updateStoreStatus(5L, request);
    }

    @Test
    void updateStoreStatus_ValidOnAliasPath_Returns200() throws Exception {
        UpdateStoreStatusRequestDTO request = new UpdateStoreStatusRequestDTO(StoreStatus.ACTIVE, null);
        when(storeService.updateStoreStatus(eq(5L), any(UpdateStoreStatusRequestDTO.class))).thenReturn(
            new StoreStatusResponseDTO(5L, StoreStatus.ACTIVE)
        );

        mockMvc
            .perform(
                patch("/api/stores/5/status").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(5))
            .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(storeService).updateStoreStatus(5L, request);
    }

    @Test
    void updateStoreStatus_MissingStatus_Returns400ValidationError() throws Exception {
        UpdateStoreStatusRequestDTO request = new UpdateStoreStatusRequestDTO(null, false);

        mockMvc
            .perform(
                patch("/api/v1/stores/5/status").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.VALIDATION_ERROR));

        verifyNoInteractions(storeService);
    }

    @Test
    void updateStoreStatus_InvalidEnumStatus_Returns400() throws Exception {
        mockMvc
            .perform(patch("/api/v1/stores/5/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"BOGUS\"}"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(storeService);
    }

    @Test
    void updateStoreStatus_StoreNotFound_Returns404NotFound() throws Exception {
        UpdateStoreStatusRequestDTO request = new UpdateStoreStatusRequestDTO(StoreStatus.INACTIVE, false);
        when(storeService.updateStoreStatus(eq(99L), any(UpdateStoreStatusRequestDTO.class))).thenThrow(
            new ResourceNotFoundException("Store", 99L)
        );

        mockMvc
            .perform(
                patch("/api/v1/stores/99/status").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.NOT_FOUND));
    }

    @Test
    void updateStoreStatus_ConfirmationRequired_Returns409WithActiveStaffCounts() throws Exception {
        UpdateStoreStatusRequestDTO request = new UpdateStoreStatusRequestDTO(StoreStatus.INACTIVE, false);
        ResponseStatusException ex = new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.CONFIRMATION_REQUIRED);
        ex.getBody().setProperty("activeManagers", 1L);
        ex.getBody().setProperty("activeCashiers", 5L);

        when(storeService.updateStoreStatus(eq(1L), any(UpdateStoreStatusRequestDTO.class))).thenThrow(ex);

        mockMvc
            .perform(
                patch("/api/v1/stores/1/status").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value(ErrorConstants.CONFIRMATION_REQUIRED))
            .andExpect(jsonPath("$.error.details[0].activeManagers").value(1))
            .andExpect(jsonPath("$.error.details[0].activeCashiers").value(5));
    }
}
