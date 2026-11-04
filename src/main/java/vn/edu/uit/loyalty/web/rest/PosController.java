package vn.edu.uit.loyalty.web.rest;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Store;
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
import vn.edu.uit.loyalty.service.dto.request.IdentifyMemberRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.InvoiceItemRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.InvoiceItemUpdateRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.ApplyVoucherResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.DraftInvoiceResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.IdentifyMemberResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceCancelResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceConfirmResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceItemUpdateResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.ProductResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RemoveVoucherResponseDTO;

@RestController
@RequestMapping({ "/api/v1", "/api" })
@PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.CASHIER + "\")")
public class PosController {

    private static final Logger LOG = LoggerFactory.getLogger(PosController.class);

    @Autowired
    private MemberService memberService;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private InvoiceService invoiceService;

    @Autowired
    private ProductService productService;

    @Autowired
    private VoucherService voucherService;

    @PostMapping("/members/identify")
    public ResponseEntity<IdentifyMemberResponseDTO> identifyMember(@Valid @RequestBody IdentifyMemberRequestDTO request) {
        LOG.debug("REST request to identify Member : {}", request);
        validateCashierStoreActive();
        return ResponseEntity.ok(memberService.identifyMember(request));
    }

    @PostMapping("/invoices")
    public ResponseEntity<DraftInvoiceResponseDTO> createDraftInvoice(@Valid @RequestBody DraftInvoiceRequestDTO request) {
        LOG.debug("REST request to create draft Invoice : {}", request);
        validateCashierStoreActive();
        return ResponseEntity.status(HttpStatus.CREATED).body(invoiceService.createDraftInvoice(request));
    }

    @GetMapping("/invoices/{id}")
    public ResponseEntity<InvoiceResponseDTO> getInvoice(@PathVariable Long id) {
        LOG.debug("REST request to get Invoice : {}", id);
        validateCashierStoreActive();
        return ResponseEntity.ok(invoiceService.getInvoice(id));
    }

    @GetMapping("/products")
    @PreAuthorize("hasAnyAuthority(\"" + AuthoritiesConstants.CASHIER + "\", \"" + AuthoritiesConstants.ADMIN + "\")")
    public ResponseEntity<PageResponseDTO<ProductResponseDTO>> getProducts(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) Long categoryId,
        @RequestParam(required = false) String status,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        LOG.debug(
            "REST request to get Products - search: {}, categoryId: {}, status: {}, page: {}, size: {}",
            search,
            categoryId,
            status,
            page,
            size
        );

        if (SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.CASHIER)) {
            validateCashierStoreActive();
        }

        PageResponseDTO<ProductResponseDTO> response = productService.getProducts(search, categoryId, status, page, size);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/invoices/{id}/items")
    public ResponseEntity<InvoiceResponseDTO> postInvoiceItem(@PathVariable Long id, @Valid @RequestBody InvoiceItemRequestDTO request) {
        LOG.debug("REST request to add item to Invoice : {}", request);
        validateCashierStoreActive();
        return ResponseEntity.status(HttpStatus.CREATED).body(invoiceService.addInvoiceItem(id, request));
    }

    @PatchMapping("/invoices/{id}/items/{itemId}")
    public ResponseEntity<InvoiceItemUpdateResponseDTO> updateInvoiceItem(
        @PathVariable Long id,
        @PathVariable Long itemId,
        @Valid @RequestBody InvoiceItemUpdateRequestDTO request
    ) {
        validateCashierStoreActive();
        return ResponseEntity.ok(invoiceService.updateInvoiceItem(id, itemId, request));
    }

    @DeleteMapping("/invoices/{id}/items/{itemId}")
    public ResponseEntity<InvoiceItemUpdateResponseDTO> deleteInvoiceItem(@PathVariable Long id, @PathVariable Long itemId) {
        validateCashierStoreActive();
        return ResponseEntity.ok(invoiceService.deleteInvoiceItem(id, itemId));
    }

    @PostMapping("/invoices/{id}/confirm")
    public ResponseEntity<InvoiceConfirmResponseDTO> comfirmInvoice(@PathVariable Long id) {
        validateCashierStoreActive();
        return ResponseEntity.ok(invoiceService.confirmInvoice(id));
    }

    @PostMapping("/invoices/{id}/voucher")
    public ResponseEntity<ApplyVoucherResponseDTO> applyVoucher(@PathVariable Long id, @Valid @RequestBody ApplyVoucherRequestDTO request) {
        LOG.debug("REST request to apply Voucher : {} to Invoice : {}", request, id);
        validateCashierStoreActive();
        return ResponseEntity.ok(voucherService.applyVoucher(id, request));
    }

    @DeleteMapping("/invoices/{id}/voucher")
    public ResponseEntity<RemoveVoucherResponseDTO> removeVoucher(@PathVariable Long id) {
        LOG.debug("REST request to remove Voucher from Invoice : {}", id);
        validateCashierStoreActive();
        return ResponseEntity.ok(voucherService.removeVoucher(id));
    }

    @PostMapping("/invoices/{id}/cancel")
    public ResponseEntity<InvoiceCancelResponseDTO> cancelInvoice(@PathVariable Long id) {
        LOG.debug("REST request to cancel Invoice : {}", id);
        validateCashierStoreActive();
        return ResponseEntity.ok(invoiceService.cancelInvoice(id));
    }

    // ──────────────────────────────────────────────────────────────
    // VALIDATING METHOD
    // ──────────────────────────────────────────────────────────────
    private void validateCashierStoreActive() {
        Long storeId = SecurityUtils.getCurrentUserStoreId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.FORBIDDEN, "STORE_INACTIVE")
        );

        Store store = storeRepository
            .findById(storeId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "STORE_INACTIVE"));

        if (store.getStatus() != StoreStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "STORE_INACTIVE");
        }
    }
}
