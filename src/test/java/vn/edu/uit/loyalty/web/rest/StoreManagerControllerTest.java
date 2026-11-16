package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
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
import vn.edu.uit.loyalty.service.StoreManagerService;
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

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(storeManagerController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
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
}
