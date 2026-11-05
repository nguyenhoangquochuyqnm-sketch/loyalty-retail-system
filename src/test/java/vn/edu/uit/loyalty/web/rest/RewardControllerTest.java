package vn.edu.uit.loyalty.web.rest;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;
import vn.edu.uit.loyalty.domain.enumeration.RewardStatus;
import vn.edu.uit.loyalty.service.RewardService;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RewardResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;

@ExtendWith(MockitoExtension.class)
class RewardControllerTest {

    @Mock
    private RewardService rewardService;

    @InjectMocks
    private RewardController rewardController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(rewardController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
    }

    @Test
    void getAllRewards_customerSuccess_omitsVersion() throws Exception {
        RewardResponseDTO rewardDTO = new RewardResponseDTO(
            10L,
            "50K Discount Voucher",
            DiscountType.FIXED,
            BigDecimal.valueOf(50000),
            BigDecimal.valueOf(200000),
            100,
            50,
            90,
            RewardStatus.ACTIVE,
            null // Non-admin: version omitted
        );
        PageResponseDTO<RewardResponseDTO> pageResponse = PageResponseDTO.of(List.of(rewardDTO), 1, 20, 1, 1);

        when(rewardService.getRewards("ACTIVE", 1, 20)).thenReturn(pageResponse);

        // Test /api/v1/rewards
        mockMvc
            .perform(get("/api/v1/rewards"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").value(10))
            .andExpect(jsonPath("$.data[0].name").value("50K Discount Voucher"))
            .andExpect(jsonPath("$.data[0].discountType").value("FIXED"))
            .andExpect(jsonPath("$.data[0].discountValue").value(50000))
            .andExpect(jsonPath("$.data[0].minInvoiceAmount").value(200000))
            .andExpect(jsonPath("$.data[0].pointsRequired").value(100))
            .andExpect(jsonPath("$.data[0].stockQuantity").value(50))
            .andExpect(jsonPath("$.data[0].validityDays").value(90))
            .andExpect(jsonPath("$.data[0].status").value("ACTIVE"))
            .andExpect(jsonPath("$.data[0].version").doesNotExist())
            .andExpect(jsonPath("$.pagination.page").value(1))
            .andExpect(jsonPath("$.pagination.size").value(20))
            .andExpect(jsonPath("$.pagination.totalElements").value(1))
            .andExpect(jsonPath("$.pagination.totalPages").value(1));

        // Test /api/rewards
        mockMvc
            .perform(get("/api/rewards"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").value(10))
            .andExpect(jsonPath("$.data[0].version").doesNotExist());
    }

    @Test
    void getAllRewards_adminSuccess_includesVersion() throws Exception {
        RewardResponseDTO rewardDTO = new RewardResponseDTO(
            10L,
            "50K Discount Voucher",
            DiscountType.FIXED,
            BigDecimal.valueOf(50000),
            BigDecimal.valueOf(200000),
            100,
            50,
            90,
            RewardStatus.ACTIVE,
            7L // Admin: version present
        );
        PageResponseDTO<RewardResponseDTO> pageResponse = PageResponseDTO.of(List.of(rewardDTO), 1, 20, 1, 1);

        when(rewardService.getRewards("ACTIVE", 1, 20)).thenReturn(pageResponse);

        mockMvc
            .perform(get("/api/v1/rewards").param("status", "ACTIVE"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").value(10))
            .andExpect(jsonPath("$.data[0].version").value(7))
            .andExpect(jsonPath("$.pagination.page").value(1));
    }

    @Test
    void getAllRewards_customerRequestsInactive_returnsForbidden() throws Exception {
        when(rewardService.getRewards("INACTIVE", 1, 20)).thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "FORBIDDEN"));

        mockMvc
            .perform(get("/api/v1/rewards").param("status", "INACTIVE"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void getAllRewards_invalidStatus_returnsBadRequest() throws Exception {
        when(rewardService.getRewards("INVALID_STATUS", 1, 20)).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, "INVALID_STATUS")
        );

        mockMvc
            .perform(get("/api/v1/rewards").param("status", "INVALID_STATUS"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("INVALID_STATUS"));
    }

    @Test
    void getAllRewards_paginationParams_passedCorrectly() throws Exception {
        RewardResponseDTO rewardDTO = new RewardResponseDTO(
            11L,
            "10% Beverage Discount",
            DiscountType.PERCENT,
            BigDecimal.valueOf(10),
            BigDecimal.ZERO,
            50,
            120,
            30,
            RewardStatus.ACTIVE,
            null
        );
        PageResponseDTO<RewardResponseDTO> pageResponse = PageResponseDTO.of(List.of(rewardDTO), 2, 10, 15, 2);

        when(rewardService.getRewards("ACTIVE", 2, 10)).thenReturn(pageResponse);

        mockMvc
            .perform(get("/api/v1/rewards").param("page", "2").param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").value(11))
            .andExpect(jsonPath("$.pagination.page").value(2))
            .andExpect(jsonPath("$.pagination.size").value(10))
            .andExpect(jsonPath("$.pagination.totalElements").value(15))
            .andExpect(jsonPath("$.pagination.totalPages").value(2));
    }
}
