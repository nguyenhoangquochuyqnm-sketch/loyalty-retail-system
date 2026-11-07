package vn.edu.uit.loyalty.web.rest;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;
import vn.edu.uit.loyalty.domain.enumeration.RewardStatus;
import vn.edu.uit.loyalty.service.RewardService;
import vn.edu.uit.loyalty.service.dto.request.CreateRewardRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateRewardRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateRewardStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateRewardStockRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RedeemResult;
import vn.edu.uit.loyalty.service.dto.response.RedeemRewardResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RewardResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RewardStatusResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RewardStockResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class RewardControllerTest {

    @Mock
    private RewardService rewardService;

    @InjectMocks
    private RewardController rewardController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(rewardController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    void getAllRewards_customerSuccess_omitsVersion() throws Exception {
        RewardResponseDTO rewardDTO = new RewardResponseDTO(
            10L,
            "50K Discount Voucher",
            "50,000 VND off on orders from 200,000 VND",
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
            .andExpect(jsonPath("$.data[0].description").value("50,000 VND off on orders from 200,000 VND"))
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
            "50,000 VND off on orders from 200,000 VND",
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
            .andExpect(jsonPath("$.data[0].description").value("50,000 VND off on orders from 200,000 VND"))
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
            null,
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

    @Test
    void redeemReward_success_returnsCreated() throws Exception {
        Long rewardId = 10L;
        String idempotencyKey = "a3b8f1d2-7e4c-4a91-b6d3-9f1e2c8d5a7b";
        Instant expiryDate = Instant.parse("2027-01-03T23:59:59Z");

        RedeemRewardResponseDTO responseDTO = new RedeemRewardResponseDTO(55L, "a3b8f1d2-7e4c-4a91-b6d3-9f1e2c8d5a7b", expiryDate, 100);

        when(rewardService.redeemReward(rewardId, idempotencyKey)).thenReturn(new RedeemResult(responseDTO, false));

        // Test /api/v1/rewards/{id}/redeem
        mockMvc
            .perform(post("/api/v1/rewards/{id}/redeem", rewardId).header("Idempotency-Key", idempotencyKey))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.voucherId").value(55))
            .andExpect(jsonPath("$.voucherCode").value("a3b8f1d2-7e4c-4a91-b6d3-9f1e2c8d5a7b"))
            .andExpect(jsonPath("$.expiryDate").value("2027-01-03T23:59:59Z"))
            .andExpect(jsonPath("$.pointsSpent").value(100));

        // Test /api/rewards/{id}/redeem
        mockMvc
            .perform(post("/api/rewards/{id}/redeem", rewardId).header("Idempotency-Key", idempotencyKey))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.voucherId").value(55));
    }

    @Test
    void redeemReward_replay_returnsOk() throws Exception {
        Long rewardId = 10L;
        String idempotencyKey = "a3b8f1d2-7e4c-4a91-b6d3-9f1e2c8d5a7b";
        Instant expiryDate = Instant.parse("2027-01-03T23:59:59Z");

        RedeemRewardResponseDTO responseDTO = new RedeemRewardResponseDTO(55L, "a3b8f1d2-7e4c-4a91-b6d3-9f1e2c8d5a7b", expiryDate, 100);

        when(rewardService.redeemReward(rewardId, idempotencyKey)).thenReturn(new RedeemResult(responseDTO, true));

        mockMvc
            .perform(post("/api/v1/rewards/{id}/redeem", rewardId).header("Idempotency-Key", idempotencyKey))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.voucherId").value(55))
            .andExpect(jsonPath("$.voucherCode").value("a3b8f1d2-7e4c-4a91-b6d3-9f1e2c8d5a7b"))
            .andExpect(jsonPath("$.expiryDate").value("2027-01-03T23:59:59Z"))
            .andExpect(jsonPath("$.pointsSpent").value(100));
    }

    @Test
    void redeemReward_missingIdempotencyKey_returnsBadRequest() throws Exception {
        Long rewardId = 10L;

        mockMvc
            .perform(post("/api/v1/rewards/{id}/redeem", rewardId))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("IDEMPOTENCY_KEY_REQUIRED"))
            .andExpect(jsonPath("$.error.message").value("Idempotency-Key header is required"));
    }

    @Test
    void redeemReward_blankIdempotencyKey_returnsBadRequest() throws Exception {
        Long rewardId = 10L;

        mockMvc
            .perform(post("/api/v1/rewards/{id}/redeem", rewardId).header("Idempotency-Key", "   "))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("IDEMPOTENCY_KEY_REQUIRED"))
            .andExpect(jsonPath("$.error.message").value("Idempotency-Key header is required"));
    }

    // ──────────────────────────────────────────────────────────────
    // 10.1 POST /rewards Tests
    // ──────────────────────────────────────────────────────────────

    @Test
    void createReward_success_returnsCreated() throws Exception {
        CreateRewardRequestDTO request = new CreateRewardRequestDTO(
            "50K Discount Voucher",
            "50,000 VND off on orders from 200,000 VND",
            DiscountType.FIXED,
            BigDecimal.valueOf(50000),
            BigDecimal.valueOf(200000),
            100,
            50,
            90
        );

        RewardResponseDTO responseDTO = new RewardResponseDTO(
            11L,
            "50K Discount Voucher",
            "50,000 VND off on orders from 200,000 VND",
            DiscountType.FIXED,
            BigDecimal.valueOf(50000),
            BigDecimal.valueOf(200000),
            100,
            50,
            90,
            RewardStatus.ACTIVE,
            0L
        );

        when(rewardService.createReward(any(CreateRewardRequestDTO.class))).thenReturn(responseDTO);

        // Test /api/v1/rewards
        mockMvc
            .perform(post("/api/v1/rewards").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(11))
            .andExpect(jsonPath("$.name").value("50K Discount Voucher"))
            .andExpect(jsonPath("$.description").value("50,000 VND off on orders from 200,000 VND"))
            .andExpect(jsonPath("$.discountType").value("FIXED"))
            .andExpect(jsonPath("$.discountValue").value(50000))
            .andExpect(jsonPath("$.minInvoiceAmount").value(200000))
            .andExpect(jsonPath("$.pointsRequired").value(100))
            .andExpect(jsonPath("$.stockQuantity").value(50))
            .andExpect(jsonPath("$.validityDays").value(90))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.version").value(0));

        // Test /api/rewards
        mockMvc
            .perform(post("/api/rewards").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(11))
            .andExpect(jsonPath("$.name").value("50K Discount Voucher"))
            .andExpect(jsonPath("$.description").value("50,000 VND off on orders from 200,000 VND"));
    }

    @Test
    void createReward_duplicateName_returnsConflict() throws Exception {
        CreateRewardRequestDTO request = new CreateRewardRequestDTO(
            "50K Discount Voucher",
            "50,000 VND off on orders from 200,000 VND",
            DiscountType.FIXED,
            BigDecimal.valueOf(50000),
            BigDecimal.valueOf(200000),
            100,
            50,
            90
        );

        when(rewardService.createReward(any(CreateRewardRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_NAME)
        );

        mockMvc
            .perform(post("/api/v1/rewards").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("DUPLICATE_NAME"))
            .andExpect(jsonPath("$.error.message").value("Reward name already exists"));
    }

    @Test
    void createReward_missingRequiredFields_returnsBadRequest() throws Exception {
        mockMvc
            .perform(post("/api/v1/rewards").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void createReward_percentDiscountExceeds100_returnsBadRequest() throws Exception {
        String json = """
        {
          "name": "Invalid Percent Voucher",
          "discountType": "PERCENT",
          "discountValue": 101,
          "pointsRequired": 100,
          "stockQuantity": 50,
          "validityDays": 90
        }
        """;

        mockMvc
            .perform(post("/api/v1/rewards").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void createReward_negativeStock_returnsBadRequest() throws Exception {
        String json = """
        {
          "name": "Negative Stock Voucher",
          "discountType": "FIXED",
          "discountValue": 50000,
          "pointsRequired": 100,
          "stockQuantity": -1,
          "validityDays": 90
        }
        """;

        mockMvc
            .perform(post("/api/v1/rewards").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void createReward_zeroPoints_returnsBadRequest() throws Exception {
        String json = """
        {
          "name": "Zero Points Voucher",
          "discountType": "FIXED",
          "discountValue": 50000,
          "pointsRequired": 0,
          "stockQuantity": 10,
          "validityDays": 90
        }
        """;

        mockMvc
            .perform(post("/api/v1/rewards").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void createReward_zeroValidityDays_returnsBadRequest() throws Exception {
        String json = """
        {
          "name": "Zero Validity Voucher",
          "discountType": "FIXED",
          "discountValue": 50000,
          "pointsRequired": 100,
          "stockQuantity": 10,
          "validityDays": 0
        }
        """;

        mockMvc
            .perform(post("/api/v1/rewards").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void createReward_zeroOrNegativeDiscountValue_returnsBadRequest() throws Exception {
        String json = """
        {
          "name": "Zero Discount Voucher",
          "discountType": "FIXED",
          "discountValue": 0,
          "pointsRequired": 100,
          "stockQuantity": 10,
          "validityDays": 30
        }
        """;

        mockMvc
            .perform(post("/api/v1/rewards").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void createReward_omittedMinInvoiceAmount_defaultsToZero() throws Exception {
        String json = """
        {
          "name": "Default Min Invoice Voucher",
          "description": "50,000 VND off on orders from 200,000 VND",
          "discountType": "FIXED",
          "discountValue": 50000,
          "pointsRequired": 100,
          "stockQuantity": 50,
          "validityDays": 90
        }
        """;

        RewardResponseDTO responseDTO = new RewardResponseDTO(
            15L,
            "Default Min Invoice Voucher",
            "50,000 VND off on orders from 200,000 VND",
            DiscountType.FIXED,
            BigDecimal.valueOf(50000),
            BigDecimal.ZERO,
            100,
            50,
            90,
            RewardStatus.ACTIVE,
            0L
        );

        when(rewardService.createReward(any(CreateRewardRequestDTO.class))).thenReturn(responseDTO);

        mockMvc
            .perform(post("/api/v1/rewards").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(15))
            .andExpect(jsonPath("$.name").value("Default Min Invoice Voucher"))
            .andExpect(jsonPath("$.description").value("50,000 VND off on orders from 200,000 VND"))
            .andExpect(jsonPath("$.minInvoiceAmount").value(0));
    }

    // ── Update Reward (10.2 PUT /rewards/{id}) ─────────────────────

    @Test
    void updateReward_success_returns200() throws Exception {
        String json = """
        {
          "name": "Updated Voucher",
          "description": "Updated Description",
          "discountType": "FIXED",
          "discountValue": 60000,
          "minInvoiceAmount": 250000,
          "pointsRequired": 120,
          "validityDays": 60,
          "version": 1
        }
        """;

        RewardResponseDTO responseDTO = new RewardResponseDTO(
            10L,
            "Updated Voucher",
            "Updated Description",
            DiscountType.FIXED,
            BigDecimal.valueOf(60000),
            BigDecimal.valueOf(250000),
            120,
            50,
            60,
            RewardStatus.ACTIVE,
            2L
        );

        when(rewardService.updateReward(eq(10L), any(UpdateRewardRequestDTO.class))).thenReturn(responseDTO);

        // Test /api/v1/rewards/{id}
        mockMvc
            .perform(put("/api/v1/rewards/10").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(10))
            .andExpect(jsonPath("$.name").value("Updated Voucher"))
            .andExpect(jsonPath("$.description").value("Updated Description"))
            .andExpect(jsonPath("$.discountType").value("FIXED"))
            .andExpect(jsonPath("$.discountValue").value(60000))
            .andExpect(jsonPath("$.minInvoiceAmount").value(250000))
            .andExpect(jsonPath("$.pointsRequired").value(120))
            .andExpect(jsonPath("$.stockQuantity").value(50))
            .andExpect(jsonPath("$.validityDays").value(60))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.version").value(2));

        // Test /api/rewards/{id}
        mockMvc
            .perform(put("/api/rewards/10").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(10));
    }

    @Test
    void updateReward_notFound_returns404() throws Exception {
        String json = """
        {
          "name": "Updated Voucher",
          "discountType": "FIXED",
          "discountValue": 60000,
          "pointsRequired": 120,
          "validityDays": 60,
          "version": 1
        }
        """;

        when(rewardService.updateReward(eq(999L), any(UpdateRewardRequestDTO.class))).thenThrow(
            new ResourceNotFoundException("Reward", 999L)
        );

        mockMvc
            .perform(put("/api/v1/rewards/999").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void updateReward_duplicateName_returns409() throws Exception {
        String json = """
        {
          "name": "Duplicate Name",
          "discountType": "FIXED",
          "discountValue": 60000,
          "pointsRequired": 120,
          "validityDays": 60,
          "version": 1
        }
        """;

        when(rewardService.updateReward(eq(10L), any(UpdateRewardRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_NAME)
        );

        mockMvc
            .perform(put("/api/v1/rewards/10").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("DUPLICATE_NAME"));
    }

    @Test
    void updateReward_versionConflict_returns409() throws Exception {
        String json = """
        {
          "name": "Updated Voucher",
          "discountType": "FIXED",
          "discountValue": 60000,
          "pointsRequired": 120,
          "validityDays": 60,
          "version": 1
        }
        """;

        when(rewardService.updateReward(eq(10L), any(UpdateRewardRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.VERSION_CONFLICT)
        );

        mockMvc
            .perform(put("/api/v1/rewards/10").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("VERSION_CONFLICT"));
    }

    @Test
    void updateReward_missingVersion_returnsBadRequest() throws Exception {
        String json = """
        {
          "name": "Updated Voucher",
          "discountType": "FIXED",
          "discountValue": 60000,
          "pointsRequired": 120,
          "validityDays": 60
        }
        """;

        mockMvc
            .perform(put("/api/v1/rewards/10").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void updateReward_percentDiscountOver100_returnsBadRequest() throws Exception {
        String json = """
        {
          "name": "Over 100 Percent Voucher",
          "discountType": "PERCENT",
          "discountValue": 105,
          "pointsRequired": 120,
          "validityDays": 60,
          "version": 1
        }
        """;

        mockMvc
            .perform(put("/api/v1/rewards/10").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void updateReward_blankName_returnsBadRequest() throws Exception {
        String json = """
        {
          "name": "   ",
          "discountType": "FIXED",
          "discountValue": 60000,
          "pointsRequired": 120,
          "validityDays": 60,
          "version": 1
        }
        """;

        mockMvc
            .perform(put("/api/v1/rewards/10").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    // ── Update Reward Stock (10.3 PATCH /rewards/{id}/stock) ────────

    @Test
    void updateRewardStock_success_returns200() throws Exception {
        String json = """
        {
          "delta": 25,
          "reason": "Restock",
          "version": 7
        }
        """;

        RewardStockResponseDTO responseDTO = new RewardStockResponseDTO(10L, 75, 50, 8L);
        when(rewardService.updateRewardStock(eq(10L), any(UpdateRewardStockRequestDTO.class))).thenReturn(responseDTO);

        // Test /api/v1/rewards/{id}/stock
        mockMvc
            .perform(patch("/api/v1/rewards/10/stock").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(10))
            .andExpect(jsonPath("$.stockQuantity").value(75))
            .andExpect(jsonPath("$.previousQuantity").value(50))
            .andExpect(jsonPath("$.version").value(8));

        // Test /api/rewards/{id}/stock
        mockMvc
            .perform(patch("/api/rewards/10/stock").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(10))
            .andExpect(jsonPath("$.stockQuantity").value(75));
    }

    @Test
    void updateRewardStock_notFound_returns404() throws Exception {
        String json = """
        {
          "delta": 10,
          "reason": "Restock",
          "version": 1
        }
        """;

        when(rewardService.updateRewardStock(eq(999L), any(UpdateRewardStockRequestDTO.class))).thenThrow(
            new ResourceNotFoundException("Reward", 999L)
        );

        mockMvc
            .perform(patch("/api/v1/rewards/999/stock").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void updateRewardStock_versionConflict_returns409() throws Exception {
        String json = """
        {
          "delta": 10,
          "reason": "Restock",
          "version": 5
        }
        """;

        when(rewardService.updateRewardStock(eq(10L), any(UpdateRewardStockRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.VERSION_CONFLICT)
        );

        mockMvc
            .perform(patch("/api/v1/rewards/10/stock").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("VERSION_CONFLICT"));
    }

    @Test
    void updateRewardStock_negativeStock_returns409() throws Exception {
        String json = """
        {
          "delta": -60,
          "reason": "Damaged items",
          "version": 7
        }
        """;

        when(rewardService.updateRewardStock(eq(10L), any(UpdateRewardStockRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.NEGATIVE_STOCK)
        );

        mockMvc
            .perform(patch("/api/v1/rewards/10/stock").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("NEGATIVE_STOCK"));
    }

    @Test
    void updateRewardStock_missingDelta_returnsBadRequest() throws Exception {
        String json = """
        {
          "reason": "Restock",
          "version": 7
        }
        """;

        mockMvc
            .perform(patch("/api/v1/rewards/10/stock").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void updateRewardStock_blankReason_returnsBadRequest() throws Exception {
        String json = """
        {
          "delta": 10,
          "reason": "   ",
          "version": 7
        }
        """;

        mockMvc
            .perform(patch("/api/v1/rewards/10/stock").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void updateRewardStock_missingVersion_returnsBadRequest() throws Exception {
        String json = """
        {
          "delta": 10,
          "reason": "Restock"
        }
        """;

        mockMvc
            .perform(patch("/api/v1/rewards/10/stock").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void updateRewardStatus_success_returns200() throws Exception {
        String json = """
        {
          "status": "INACTIVE"
        }
        """;

        RewardStatusResponseDTO responseDTO = new RewardStatusResponseDTO(10L, RewardStatus.INACTIVE);
        when(rewardService.updateRewardStatus(eq(10L), any(UpdateRewardStatusRequestDTO.class))).thenReturn(responseDTO);

        mockMvc
            .perform(patch("/api/v1/rewards/10/status").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(10))
            .andExpect(jsonPath("$.status").value("INACTIVE"));
    }

    @Test
    void updateRewardStatus_apiRewardsPath_returns200() throws Exception {
        String json = """
        {
          "status": "ACTIVE"
        }
        """;

        RewardStatusResponseDTO responseDTO = new RewardStatusResponseDTO(10L, RewardStatus.ACTIVE);
        when(rewardService.updateRewardStatus(eq(10L), any(UpdateRewardStatusRequestDTO.class))).thenReturn(responseDTO);

        mockMvc
            .perform(patch("/api/rewards/10/status").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(10))
            .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void updateRewardStatus_notFound_returns404() throws Exception {
        String json = """
        {
          "status": "INACTIVE"
        }
        """;

        when(rewardService.updateRewardStatus(eq(999L), any(UpdateRewardStatusRequestDTO.class))).thenThrow(
            new ResourceNotFoundException("Reward", 999L)
        );

        mockMvc
            .perform(patch("/api/v1/rewards/999/status").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void updateRewardStatus_missingStatus_returnsBadRequest() throws Exception {
        String json = "{}";

        mockMvc
            .perform(patch("/api/v1/rewards/10/status").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void updateRewardStatus_invalidStatus_returnsBadRequest() throws Exception {
        String json = """
        {
          "status": "INVALID_STATUS"
        }
        """;

        mockMvc
            .perform(patch("/api/v1/rewards/10/status").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void deleteReward_success_returns204() throws Exception {
        doNothing().when(rewardService).deleteReward(10L);

        mockMvc.perform(delete("/api/v1/rewards/10")).andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/rewards/10")).andExpect(status().isNoContent());

        verify(rewardService, times(2)).deleteReward(10L);
    }

    @Test
    void deleteReward_hasRedemptionHistory_returns409() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.HAS_REDEMPTION_HISTORY))
            .when(rewardService)
            .deleteReward(10L);

        mockMvc
            .perform(delete("/api/v1/rewards/10"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("HAS_REDEMPTION_HISTORY"));
    }

    @Test
    void deleteReward_notFound_returns404() throws Exception {
        doThrow(new ResourceNotFoundException("Reward", 999L)).when(rewardService).deleteReward(999L);

        mockMvc
            .perform(delete("/api/v1/rewards/999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }
}
