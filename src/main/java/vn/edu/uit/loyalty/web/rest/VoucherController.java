package vn.edu.uit.loyalty.web.rest;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.VoucherService;
import vn.edu.uit.loyalty.service.dto.request.CancelVoucherRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.CancelVoucherResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.VoucherResponseDTO;

@RestController
@RequestMapping({ "/api/v1/vouchers", "/api/vouchers" })
public class VoucherController {

    private static final Logger LOG = LoggerFactory.getLogger(VoucherController.class);

    @Autowired
    private VoucherService voucherService;

    @GetMapping({ "", "/" })
    @PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")")
    public ResponseEntity<PageResponseDTO<VoucherResponseDTO>> getVouchers(
        @RequestParam(required = false) Long rewardId,
        @RequestParam(required = false) Long memberId,
        @RequestParam(required = false) String code,
        @RequestParam(required = false) String status,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        LOG.debug(
            "REST request to get Vouchers - rewardId: {}, memberId: {}, code: {}, status: {}, page: {}, size: {}",
            rewardId,
            memberId,
            code,
            status,
            page,
            size
        );
        return ResponseEntity.ok(voucherService.getVouchers(rewardId, memberId, code, status, page, size));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")")
    public ResponseEntity<CancelVoucherResponseDTO> cancelVoucher(
        @PathVariable("id") Long id,
        @Valid @RequestBody CancelVoucherRequestDTO request
    ) {
        LOG.debug("REST request to cancel Voucher : {}, {}", id, request);
        return ResponseEntity.ok(voucherService.cancelVoucher(id, request));
    }
}
