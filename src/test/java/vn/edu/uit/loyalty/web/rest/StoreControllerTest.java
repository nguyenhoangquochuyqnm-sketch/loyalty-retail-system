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
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.StoreService;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreListItemResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreListItemResponseDTO.ManagerSummaryDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;

@ExtendWith(MockitoExtension.class)
class StoreControllerTest {

    @Mock
    private StoreService storeService;

    @InjectMocks
    private StoreController storeController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(storeController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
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
}
