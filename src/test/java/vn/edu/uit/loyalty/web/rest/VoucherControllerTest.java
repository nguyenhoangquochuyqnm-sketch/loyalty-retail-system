package vn.edu.uit.loyalty.web.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.enumeration.VoucherStatus;
import vn.edu.uit.loyalty.service.VoucherService;
import vn.edu.uit.loyalty.service.dto.request.CancelVoucherRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.CancelVoucherResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.VoucherResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class VoucherControllerTest {

    @Mock
    private VoucherService voucherService;

    @InjectMocks
    private VoucherController voucherController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(voucherController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
    }

    @Test
    void getVouchers_success_returns200() throws Exception {
        Instant issuedAt = Instant.parse("2026-09-20T10:00:00Z");
        Instant expiryDate = Instant.parse("2026-12-20T23:59:59Z");

        VoucherResponseDTO voucherDTO = new VoucherResponseDTO(
            55L,
            "a3b8f1d2-0000-0000-0000-000000000000",
            "50K Discount Voucher",
            "Nguyen Van A",
            VoucherStatus.ACTIVE,
            issuedAt,
            expiryDate
        );

        PageResponseDTO<VoucherResponseDTO> pageResponse = PageResponseDTO.of(List.of(voucherDTO), 1, 20, 1, 1);

        when(voucherService.getVouchers(null, null, null, null, 1, 20)).thenReturn(pageResponse);

        mockMvc
            .perform(get("/api/v1/vouchers"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").value(55))
            .andExpect(jsonPath("$.data[0].code").value("a3b8f1d2-0000-0000-0000-000000000000"))
            .andExpect(jsonPath("$.data[0].rewardName").value("50K Discount Voucher"))
            .andExpect(jsonPath("$.data[0].memberName").value("Nguyen Van A"))
            .andExpect(jsonPath("$.data[0].status").value("ACTIVE"))
            .andExpect(jsonPath("$.data[0].issuedAt").value("2026-09-20T10:00:00Z"))
            .andExpect(jsonPath("$.data[0].expiryDate").value("2026-12-20T23:59:59Z"))
            .andExpect(jsonPath("$.pagination.page").value(1))
            .andExpect(jsonPath("$.pagination.size").value(20))
            .andExpect(jsonPath("$.pagination.totalElements").value(1))
            .andExpect(jsonPath("$.pagination.totalPages").value(1));
    }

    @Test
    void getVouchers_apiVouchersPath_returns200() throws Exception {
        PageResponseDTO<VoucherResponseDTO> emptyPage = PageResponseDTO.of(List.of(), 1, 20, 0, 0);

        when(voucherService.getVouchers(null, null, null, null, 1, 20)).thenReturn(emptyPage);

        mockMvc
            .perform(get("/api/vouchers"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.pagination.page").value(1))
            .andExpect(jsonPath("$.pagination.size").value(20));
    }

    @Test
    void getVouchers_withFilters_passesParametersToService() throws Exception {
        PageResponseDTO<VoucherResponseDTO> emptyPage = PageResponseDTO.of(List.of(), 2, 10, 0, 0);

        when(voucherService.getVouchers(10L, 3L, "a3b8f1d2", "ACTIVE", 2, 10)).thenReturn(emptyPage);

        mockMvc
            .perform(
                get("/api/v1/vouchers")
                    .param("rewardId", "10")
                    .param("memberId", "3")
                    .param("code", "a3b8f1d2")
                    .param("status", "ACTIVE")
                    .param("page", "2")
                    .param("size", "10")
            )
            .andExpect(status().isOk());

        verify(voucherService).getVouchers(10L, 3L, "a3b8f1d2", "ACTIVE", 2, 10);
    }

    @Test
    void getVouchers_invalidStatus_returns400() throws Exception {
        when(voucherService.getVouchers(null, null, null, "INVALID", 1, 20)).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR)
        );

        mockMvc
            .perform(get("/api/v1/vouchers").param("status", "INVALID"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void cancelVoucher_success_returns200() throws Exception {
        String json = """
        {
          "reason": "Issued by mistake"
        }
        """;

        CancelVoucherResponseDTO responseDTO = new CancelVoucherResponseDTO(55L, VoucherStatus.CANCELLED);
        when(voucherService.cancelVoucher(eq(55L), any(CancelVoucherRequestDTO.class))).thenReturn(responseDTO);

        mockMvc
            .perform(patch("/api/v1/vouchers/55/cancel").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(55))
            .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void cancelVoucher_apiVouchersPath_returns200() throws Exception {
        String json = """
        {
          "reason": "Issued by mistake"
        }
        """;

        CancelVoucherResponseDTO responseDTO = new CancelVoucherResponseDTO(55L, VoucherStatus.CANCELLED);
        when(voucherService.cancelVoucher(eq(55L), any(CancelVoucherRequestDTO.class))).thenReturn(responseDTO);

        mockMvc
            .perform(patch("/api/vouchers/55/cancel").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(55))
            .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void cancelVoucher_notFound_returns404() throws Exception {
        String json = """
        {
          "reason": "Issued by mistake"
        }
        """;

        when(voucherService.cancelVoucher(eq(999L), any(CancelVoucherRequestDTO.class))).thenThrow(
            new ResourceNotFoundException("Voucher", 999L)
        );

        mockMvc
            .perform(patch("/api/v1/vouchers/999/cancel").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void cancelVoucher_notCancellable_returns409() throws Exception {
        String json = """
        {
          "reason": "Issued by mistake"
        }
        """;

        when(voucherService.cancelVoucher(eq(55L), any(CancelVoucherRequestDTO.class))).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.VOUCHER_NOT_CANCELLABLE)
        );

        mockMvc
            .perform(patch("/api/v1/vouchers/55/cancel").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("VOUCHER_NOT_CANCELLABLE"));
    }

    @Test
    void cancelVoucher_missingReason_returns400() throws Exception {
        String json = "{}";

        mockMvc
            .perform(patch("/api/v1/vouchers/55/cancel").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void cancelVoucher_blankReason_returns400() throws Exception {
        String json = """
        {
          "reason": "   "
        }
        """;

        mockMvc
            .perform(patch("/api/v1/vouchers/55/cancel").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }
}
