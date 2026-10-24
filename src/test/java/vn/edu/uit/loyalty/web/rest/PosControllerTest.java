package vn.edu.uit.loyalty.web.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.repository.StoreRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.InvoiceService;
import vn.edu.uit.loyalty.service.MemberService;
import vn.edu.uit.loyalty.service.dto.request.DraftInvoiceRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.DraftInvoiceResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;

@ExtendWith(MockitoExtension.class)
class PosControllerTest {

    @Mock
    private MemberService memberService;

    @Mock
    private StoreRepository storeRepository;

    @Mock
    private InvoiceService invoiceService;

    @InjectMocks
    private PosController posController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;
    private MockedStatic<SecurityUtils> mockedSecurityUtils;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(posController)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .build();
        objectMapper = new ObjectMapper();
        mockedSecurityUtils = mockStatic(SecurityUtils.class);
    }

    @AfterEach
    void tearDown() {
        mockedSecurityUtils.close();
    }

    @Test
    void createDraftInvoice_success() throws Exception {
        Long storeId = 1L;
        Long memberId = 1234L;

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.ACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        DraftInvoiceResponseDTO responseDTO = new DraftInvoiceResponseDTO(
            2001L,
            null,
            InvoiceStatus.DRAFT,
            memberId,
            storeId,
            Collections.emptyList(),
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            null
        );
        when(invoiceService.createDraftInvoice(any(DraftInvoiceRequestDTO.class))).thenReturn(responseDTO);

        DraftInvoiceRequestDTO requestDTO = new DraftInvoiceRequestDTO(memberId);

        mockMvc
            .perform(post("/api/invoices").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(requestDTO)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(2001))
            .andExpect(jsonPath("$.invoiceNo").doesNotExist())
            .andExpect(jsonPath("$.status").value("DRAFT"))
            .andExpect(jsonPath("$.memberId").value(1234))
            .andExpect(jsonPath("$.storeId").value(1))
            .andExpect(jsonPath("$.items").isArray())
            .andExpect(jsonPath("$.items").isEmpty())
            .andExpect(jsonPath("$.grossTotal").value(0))
            .andExpect(jsonPath("$.discountAmount").value(0))
            .andExpect(jsonPath("$.total").value(0))
            .andExpect(jsonPath("$.voucher").doesNotExist());

        // Also test /api/v1/invoices route
        mockMvc
            .perform(post("/api/v1/invoices").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(requestDTO)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(2001));
    }

    @Test
    void createDraftInvoice_storeInactive_returnsForbidden() throws Exception {
        Long storeId = 1L;
        Long memberId = 1234L;

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.INACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        DraftInvoiceRequestDTO requestDTO = new DraftInvoiceRequestDTO(memberId);

        mockMvc
            .perform(post("/api/invoices").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(requestDTO)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value("STORE_INACTIVE"));

        verifyNoInteractions(invoiceService);
    }

    @Test
    void createDraftInvoice_missingMemberId_returnsBadRequest() throws Exception {
        mockMvc
            .perform(post("/api/invoices").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }
}
