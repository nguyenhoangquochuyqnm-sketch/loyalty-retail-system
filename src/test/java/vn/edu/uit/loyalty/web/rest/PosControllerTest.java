package vn.edu.uit.loyalty.web.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;
import vn.edu.uit.loyalty.domain.enumeration.ProductStatus;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.repository.StoreRepository;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.InvoiceService;
import vn.edu.uit.loyalty.service.MemberService;
import vn.edu.uit.loyalty.service.ProductService;
import vn.edu.uit.loyalty.service.VoucherService;
import vn.edu.uit.loyalty.service.dto.request.ApplyVoucherRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.DraftInvoiceRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.InvoiceItemUpdateRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.ApplyVoucherResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.DraftInvoiceResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceCancelResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceConfirmResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceItemUpdateResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceResponseDTO.InvoiceItemResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceResponseDTO.InvoiceVoucherResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.ProductResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RemoveVoucherResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ExceptionTranslator;

@ExtendWith(MockitoExtension.class)
class PosControllerTest {

    @Mock
    private MemberService memberService;

    @Mock
    private StoreRepository storeRepository;

    @Mock
    private InvoiceService invoiceService;

    @Mock
    private ProductService productService;

    @Mock
    private VoucherService voucherService;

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

    // ──────────────────────────────────────────────────────────────
    // 4.3 GET /products Tests
    // ──────────────────────────────────────────────────────────────

    @Test
    void getProducts_asCashier_success() throws Exception {
        Long storeId = 1L;
        mockedSecurityUtils.when(() -> SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.CASHIER)).thenReturn(true);
        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.ACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        ProductResponseDTO product = new ProductResponseDTO(
            101L,
            "PRD-001",
            "Premium Coffee",
            BigDecimal.valueOf(50000),
            5L,
            "Beverages",
            ProductStatus.ACTIVE
        );
        PageResponseDTO<ProductResponseDTO> pageResponse = PageResponseDTO.of(List.of(product), 1, 20, 1, 1);

        when(productService.getProducts(null, null, null, 1, 20)).thenReturn(pageResponse);

        // Test /api/v1/products
        mockMvc
            .perform(get("/api/v1/products"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.data[0].id").value(101))
            .andExpect(jsonPath("$.data[0].code").value("PRD-001"))
            .andExpect(jsonPath("$.data[0].name").value("Premium Coffee"))
            .andExpect(jsonPath("$.data[0].price").value(50000))
            .andExpect(jsonPath("$.data[0].categoryId").value(5))
            .andExpect(jsonPath("$.data[0].categoryName").value("Beverages"))
            .andExpect(jsonPath("$.data[0].status").value("ACTIVE"))
            .andExpect(jsonPath("$.pagination.page").value(1))
            .andExpect(jsonPath("$.pagination.size").value(20))
            .andExpect(jsonPath("$.pagination.totalElements").value(1))
            .andExpect(jsonPath("$.pagination.totalPages").value(1));

        // Test /api/products
        mockMvc.perform(get("/api/products")).andExpect(status().isOk()).andExpect(jsonPath("$.data[0].id").value(101));
    }

    @Test
    void getProducts_withFilters_success() throws Exception {
        Long storeId = 1L;
        mockedSecurityUtils.when(() -> SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.CASHIER)).thenReturn(true);
        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.ACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        ProductResponseDTO product = new ProductResponseDTO(
            101L,
            "PRD-001",
            "Premium Coffee",
            BigDecimal.valueOf(50000),
            5L,
            "Beverages",
            ProductStatus.ACTIVE
        );
        PageResponseDTO<ProductResponseDTO> pageResponse = PageResponseDTO.of(List.of(product), 2, 10, 15, 2);

        when(productService.getProducts("coffee", 5L, "ACTIVE", 2, 10)).thenReturn(pageResponse);

        mockMvc
            .perform(
                get("/api/v1/products")
                    .param("search", "coffee")
                    .param("categoryId", "5")
                    .param("status", "ACTIVE")
                    .param("page", "2")
                    .param("size", "10")
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].id").value(101))
            .andExpect(jsonPath("$.pagination.page").value(2))
            .andExpect(jsonPath("$.pagination.size").value(10))
            .andExpect(jsonPath("$.pagination.totalElements").value(15))
            .andExpect(jsonPath("$.pagination.totalPages").value(2));
    }

    @Test
    void getProducts_cashierStoreInactive_returnsForbidden() throws Exception {
        Long storeId = 1L;
        mockedSecurityUtils.when(() -> SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.CASHIER)).thenReturn(true);
        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.INACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        mockMvc
            .perform(get("/api/v1/products"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value("STORE_INACTIVE"));

        verifyNoInteractions(productService);
    }

    @Test
    void getProducts_asAdmin_skipsStoreCheck() throws Exception {
        mockedSecurityUtils.when(() -> SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.CASHIER)).thenReturn(false);

        PageResponseDTO<ProductResponseDTO> pageResponse = PageResponseDTO.of(Collections.emptyList(), 1, 20, 0, 0);
        when(productService.getProducts(null, null, "INACTIVE", 1, 20)).thenReturn(pageResponse);

        mockMvc
            .perform(get("/api/v1/products").param("status", "INACTIVE"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isEmpty())
            .andExpect(jsonPath("$.pagination.totalElements").value(0));

        verifyNoInteractions(storeRepository);
    }

    @Test
    void getProducts_cashierRequestsInactive_throwsForbidden() throws Exception {
        Long storeId = 1L;
        mockedSecurityUtils.when(() -> SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.CASHIER)).thenReturn(true);
        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.ACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        when(productService.getProducts(null, null, "INACTIVE", 1, 20)).thenThrow(
            new ResponseStatusException(HttpStatus.FORBIDDEN, "FORBIDDEN")
        );

        mockMvc
            .perform(get("/api/v1/products").param("status", "INACTIVE"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void getProducts_invalidStatus_throwsBadRequest() throws Exception {
        Long storeId = 1L;
        mockedSecurityUtils.when(() -> SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.CASHIER)).thenReturn(true);
        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.ACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        when(productService.getProducts(null, null, "INVALID", 1, 20)).thenThrow(
            new ResponseStatusException(HttpStatus.BAD_REQUEST, "INVALID_STATUS")
        );

        mockMvc
            .perform(get("/api/v1/products").param("status", "INVALID"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("INVALID_STATUS"));
    }

    // ──────────────────────────────────────────────────────────────
    // PATCH /invoices/{id}/items/{itemId} Tests
    // ──────────────────────────────────────────────────────────────

    @Test
    void updateInvoiceItem_success() throws Exception {
        Long storeId = 1L;
        Long invoiceId = 100L;
        Long itemId = 200L;

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.ACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        InvoiceItemResponseDTO itemDTO = new InvoiceItemResponseDTO(
            itemId,
            50L,
            "Espresso",
            "Coffee",
            BigDecimal.valueOf(30000),
            3,
            BigDecimal.valueOf(90000)
        );

        InvoiceItemUpdateResponseDTO responseDTO = new InvoiceItemUpdateResponseDTO(
            invoiceId,
            null,
            InvoiceStatus.DRAFT,
            1234L,
            List.of(itemDTO),
            BigDecimal.valueOf(90000),
            BigDecimal.ZERO,
            BigDecimal.valueOf(90000),
            null,
            false,
            null
        );

        when(invoiceService.updateInvoiceItem(eq(invoiceId), eq(itemId), any(InvoiceItemUpdateRequestDTO.class))).thenReturn(responseDTO);

        InvoiceItemUpdateRequestDTO requestDTO = new InvoiceItemUpdateRequestDTO(3);

        mockMvc
            .perform(
                patch("/api/v1/invoices/{id}/items/{itemId}", invoiceId, itemId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(requestDTO))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(100))
            .andExpect(jsonPath("$.status").value("DRAFT"))
            .andExpect(jsonPath("$.grossTotal").value(90000))
            .andExpect(jsonPath("$.discountAmount").value(0))
            .andExpect(jsonPath("$.total").value(90000))
            .andExpect(jsonPath("$.voucherRemoved").value(false))
            .andExpect(jsonPath("$.items[0].id").value(200))
            .andExpect(jsonPath("$.items[0].quantity").value(3))
            .andExpect(jsonPath("$.items[0].lineTotal").value(90000));

        // Also test /api/invoices/{id}/items/{itemId} route
        mockMvc
            .perform(
                patch("/api/invoices/{id}/items/{itemId}", invoiceId, itemId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(requestDTO))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(100));
    }

    @Test
    void updateInvoiceItem_cashierStoreInactive_returnsForbidden() throws Exception {
        Long storeId = 1L;
        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.INACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        InvoiceItemUpdateRequestDTO requestDTO = new InvoiceItemUpdateRequestDTO(3);

        mockMvc
            .perform(
                patch("/api/v1/invoices/100/items/200")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(requestDTO))
            )
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value("STORE_INACTIVE"));

        verifyNoInteractions(invoiceService);
    }

    @Test
    void updateInvoiceItem_missingQuantity_returnsBadRequest() throws Exception {
        mockMvc
            .perform(patch("/api/v1/invoices/100/items/200").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    // ──────────────────────────────────────────────────────────────
    // DELETE /invoices/{id}/items/{itemId} Tests
    // ──────────────────────────────────────────────────────────────

    @Test
    void deleteInvoiceItem_success() throws Exception {
        Long storeId = 1L;
        Long invoiceId = 100L;
        Long itemId = 200L;

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.ACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        InvoiceItemUpdateResponseDTO responseDTO = new InvoiceItemUpdateResponseDTO(
            invoiceId,
            null,
            InvoiceStatus.DRAFT,
            1234L,
            Collections.emptyList(),
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            null,
            false,
            null
        );

        when(invoiceService.deleteInvoiceItem(invoiceId, itemId)).thenReturn(responseDTO);

        mockMvc
            .perform(delete("/api/v1/invoices/{id}/items/{itemId}", invoiceId, itemId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(100))
            .andExpect(jsonPath("$.status").value("DRAFT"))
            .andExpect(jsonPath("$.items").isEmpty())
            .andExpect(jsonPath("$.grossTotal").value(0))
            .andExpect(jsonPath("$.total").value(0));

        // Also test /api/invoices/{id}/items/{itemId} route
        mockMvc.perform(delete("/api/invoices/{id}/items/{itemId}", invoiceId, itemId)).andExpect(status().isOk());
    }

    @Test
    void deleteInvoiceItem_cashierStoreInactive_returnsForbidden() throws Exception {
        Long storeId = 1L;
        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.INACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        mockMvc
            .perform(delete("/api/v1/invoices/100/items/200"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value("STORE_INACTIVE"));

        verifyNoInteractions(invoiceService);
    }

    // ──────────────────────────────────────────────────────────────
    // POST /invoices/{id}/confirm Tests
    // ──────────────────────────────────────────────────────────────

    @Test
    void confirmInvoice_success() throws Exception {
        Long storeId = 1L;
        Long invoiceId = 100L;

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.ACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        InvoiceConfirmResponseDTO responseDTO = new InvoiceConfirmResponseDTO(
            "INV-20261005-001",
            BigDecimal.valueOf(500000),
            BigDecimal.valueOf(50000),
            BigDecimal.valueOf(450000),
            50,
            null
        );

        when(invoiceService.confirmInvoice(invoiceId)).thenReturn(responseDTO);

        mockMvc
            .perform(post("/api/v1/invoices/{id}/confirm", invoiceId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.invoiceNo").value("INV-20261005-001"))
            .andExpect(jsonPath("$.grossTotal").value(500000))
            .andExpect(jsonPath("$.discountAmount").value(50000))
            .andExpect(jsonPath("$.totalPaid").value(450000))
            .andExpect(jsonPath("$.pointsEarned").value(50));

        // Also test /api/invoices/{id}/confirm
        mockMvc.perform(post("/api/invoices/{id}/confirm", invoiceId)).andExpect(status().isOk());
    }

    @Test
    void confirmInvoice_storeInactive_returnsForbidden() throws Exception {
        Long storeId = 1L;
        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.INACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        mockMvc
            .perform(post("/api/v1/invoices/100/confirm"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value("STORE_INACTIVE"));

        verifyNoInteractions(invoiceService);
    }

    // ──────────────────────────────────────────────────────────────
    // 4.8 GET /invoices/{id} Tests
    // ──────────────────────────────────────────────────────────────

    @Test
    void getInvoice_draft_success() throws Exception {
        Long storeId = 1L;
        Long invoiceId = 2001L;

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.ACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        InvoiceItemResponseDTO itemDTO = new InvoiceItemResponseDTO(
            9001L,
            101L,
            "Premium Coffee",
            "Drinks",
            BigDecimal.valueOf(50000),
            10,
            BigDecimal.valueOf(500000)
        );

        InvoiceVoucherResponseDTO voucherDTO = new InvoiceVoucherResponseDTO(
            55L,
            "a3b8f1d2-0000-0000-0000-000000000000",
            Instant.parse("2026-10-05T08:45:00Z")
        );

        InvoiceResponseDTO responseDTO = new InvoiceResponseDTO(
            2001L,
            null,
            InvoiceStatus.DRAFT,
            1234L,
            List.of(itemDTO),
            BigDecimal.valueOf(500000),
            BigDecimal.valueOf(50000),
            BigDecimal.valueOf(450000),
            voucherDTO
        );

        when(invoiceService.getInvoice(invoiceId)).thenReturn(responseDTO);

        mockMvc
            .perform(get("/api/v1/invoices/{id}", invoiceId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(2001))
            .andExpect(jsonPath("$.invoiceNo").doesNotExist())
            .andExpect(jsonPath("$.status").value("DRAFT"))
            .andExpect(jsonPath("$.memberId").value(1234))
            .andExpect(jsonPath("$.items").isArray())
            .andExpect(jsonPath("$.items[0].id").value(9001))
            .andExpect(jsonPath("$.items[0].productId").value(101))
            .andExpect(jsonPath("$.items[0].productName").value("Premium Coffee"))
            .andExpect(jsonPath("$.items[0].categoryName").value("Drinks"))
            .andExpect(jsonPath("$.items[0].unitPrice").value(50000))
            .andExpect(jsonPath("$.items[0].quantity").value(10))
            .andExpect(jsonPath("$.items[0].lineTotal").value(500000))
            .andExpect(jsonPath("$.grossTotal").value(500000))
            .andExpect(jsonPath("$.discountAmount").value(50000))
            .andExpect(jsonPath("$.total").value(450000))
            .andExpect(jsonPath("$.voucher.id").value(55))
            .andExpect(jsonPath("$.voucher.code").value("a3b8f1d2-0000-0000-0000-000000000000"))
            .andExpect(jsonPath("$.voucher.lockExpiresAt").value("2026-10-05T08:45:00Z"));

        // Also test /api/invoices/{id} route
        mockMvc.perform(get("/api/invoices/{id}", invoiceId)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(2001));
    }

    @Test
    void getInvoice_paid_success() throws Exception {
        Long storeId = 1L;
        Long invoiceId = 2001L;

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.ACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        InvoiceResponseDTO responseDTO = new InvoiceResponseDTO(
            2001L,
            "INV-20261005-001",
            InvoiceStatus.PAID,
            1234L,
            Collections.emptyList(),
            BigDecimal.valueOf(500000),
            BigDecimal.valueOf(50000),
            BigDecimal.valueOf(450000),
            null
        );

        when(invoiceService.getInvoice(invoiceId)).thenReturn(responseDTO);

        mockMvc
            .perform(get("/api/v1/invoices/{id}", invoiceId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(2001))
            .andExpect(jsonPath("$.invoiceNo").value("INV-20261005-001"))
            .andExpect(jsonPath("$.status").value("PAID"))
            .andExpect(jsonPath("$.grossTotal").value(500000))
            .andExpect(jsonPath("$.total").value(450000));

        // Also test /api/invoices/{id} route
        mockMvc
            .perform(get("/api/invoices/{id}", invoiceId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(2001))
            .andExpect(jsonPath("$.invoiceNo").value("INV-20261005-001"));
    }

    @Test
    void getInvoice_storeInactive_returnsForbidden() throws Exception {
        Long storeId = 1L;
        Long invoiceId = 2001L;

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.INACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        mockMvc
            .perform(get("/api/v1/invoices/{id}", invoiceId))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value("STORE_INACTIVE"));

        verifyNoInteractions(invoiceService);
    }

    @Test
    void applyVoucher_success_returnsOk() throws Exception {
        Long storeId = 1L;
        Long invoiceId = 2001L;
        java.util.UUID voucherCode = java.util.UUID.randomUUID();

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.ACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        ApplyVoucherRequestDTO requestDTO = new ApplyVoucherRequestDTO(voucherCode, false);
        Instant lockExpiresAt = Instant.parse("2026-10-05T08:45:00Z");
        ApplyVoucherResponseDTO responseDTO = new ApplyVoucherResponseDTO(
            BigDecimal.valueOf(50000),
            BigDecimal.valueOf(450000),
            lockExpiresAt,
            null
        );

        when(voucherService.applyVoucher(eq(invoiceId), any(ApplyVoucherRequestDTO.class))).thenReturn(responseDTO);

        mockMvc
            .perform(
                post("/api/v1/invoices/{id}/voucher", invoiceId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(requestDTO))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.discountAmount").value(50000))
            .andExpect(jsonPath("$.newTotal").value(450000))
            .andExpect(jsonPath("$.lockExpiresAt").value("2026-10-05T08:45:00Z"))
            .andExpect(jsonPath("$.replacedVoucherCode").doesNotExist());
    }

    @Test
    void applyVoucher_storeInactive_returnsForbidden() throws Exception {
        Long storeId = 1L;
        Long invoiceId = 2001L;
        java.util.UUID voucherCode = java.util.UUID.randomUUID();

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.INACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        ApplyVoucherRequestDTO requestDTO = new ApplyVoucherRequestDTO(voucherCode, false);

        mockMvc
            .perform(
                post("/api/v1/invoices/{id}/voucher", invoiceId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(requestDTO))
            )
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value("STORE_INACTIVE"));

        verifyNoInteractions(voucherService);
    }

    // ──────────────────────────────────────────────────────────────
    // 4.10 DELETE /invoices/{id}/voucher Tests
    // ──────────────────────────────────────────────────────────────

    @Test
    void removeVoucher_success_returnsOk() throws Exception {
        Long storeId = 1L;
        Long invoiceId = 2001L;

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.ACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        RemoveVoucherResponseDTO responseDTO = new RemoveVoucherResponseDTO(
            "Voucher released",
            BigDecimal.ZERO,
            BigDecimal.valueOf(500000)
        );

        when(voucherService.removeVoucher(invoiceId)).thenReturn(responseDTO);

        mockMvc
            .perform(delete("/api/v1/invoices/{id}/voucher", invoiceId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").value("Voucher released"))
            .andExpect(jsonPath("$.discountAmount").value(0))
            .andExpect(jsonPath("$.newTotal").value(500000));

        // Also test /api/invoices/{id}/voucher route
        mockMvc
            .perform(delete("/api/invoices/{id}/voucher", invoiceId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").value("Voucher released"))
            .andExpect(jsonPath("$.discountAmount").value(0))
            .andExpect(jsonPath("$.newTotal").value(500000));
    }

    @Test
    void removeVoucher_noVoucherApplied_returnsNotFound() throws Exception {
        Long storeId = 1L;
        Long invoiceId = 2001L;

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.ACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        when(voucherService.removeVoucher(invoiceId)).thenThrow(
            new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorConstants.NO_VOUCHER_APPLIED)
        );

        mockMvc
            .perform(delete("/api/v1/invoices/{id}/voucher", invoiceId))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("NO_VOUCHER_APPLIED"));
    }

    @Test
    void removeVoucher_storeInactive_returnsForbidden() throws Exception {
        Long storeId = 1L;
        Long invoiceId = 2001L;

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.INACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        mockMvc
            .perform(delete("/api/v1/invoices/{id}/voucher", invoiceId))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value("STORE_INACTIVE"));

        verifyNoInteractions(voucherService);
    }

    // ──────────────────────────────────────────────────────────────
    // 4.11 POST /invoices/{id}/cancel Tests
    // ──────────────────────────────────────────────────────────────

    @Test
    void cancelInvoice_success_returnsOk() throws Exception {
        Long storeId = 1L;
        Long invoiceId = 2001L;

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.ACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        InvoiceCancelResponseDTO responseDTO = new InvoiceCancelResponseDTO(invoiceId, InvoiceStatus.CANCELLED);
        when(invoiceService.cancelInvoice(invoiceId)).thenReturn(responseDTO);

        mockMvc
            .perform(post("/api/v1/invoices/{id}/cancel", invoiceId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(2001))
            .andExpect(jsonPath("$.status").value("CANCELLED"));

        // Also test /api/invoices/{id}/cancel route
        mockMvc
            .perform(post("/api/invoices/{id}/cancel", invoiceId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(2001))
            .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void cancelInvoice_invoiceNotDraft_returnsConflict() throws Exception {
        Long storeId = 1L;
        Long invoiceId = 2001L;

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.ACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        when(invoiceService.cancelInvoice(invoiceId)).thenThrow(
            new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.INVOICE_NOT_DRAFT)
        );

        mockMvc
            .perform(post("/api/v1/invoices/{id}/cancel", invoiceId))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error.code").value("INVOICE_NOT_DRAFT"));
    }

    @Test
    void cancelInvoice_storeInactive_returnsForbidden() throws Exception {
        Long storeId = 1L;
        Long invoiceId = 2001L;

        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        Store store = new Store();
        store.setId(storeId);
        store.setStatus(StoreStatus.INACTIVE);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));

        mockMvc
            .perform(post("/api/v1/invoices/{id}/cancel", invoiceId))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error.code").value("STORE_INACTIVE"));

        verifyNoInteractions(invoiceService);
    }
}
