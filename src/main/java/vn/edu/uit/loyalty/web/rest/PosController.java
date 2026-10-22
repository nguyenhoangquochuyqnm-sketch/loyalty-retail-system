package vn.edu.uit.loyalty.web.rest;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.repository.StoreRepository;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.MemberService;
import vn.edu.uit.loyalty.service.dto.request.IdentifyMemberRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.IdentifyMemberResponseDTO;

@RestController
@RequestMapping({ "/api/v1", "/api" })
@PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.CASHIER + "\")")
public class PosController {

    private static final Logger LOG = LoggerFactory.getLogger(PosController.class);

    private final MemberService memberService;
    private final StoreRepository storeRepository;

    public PosController(MemberService memberService, StoreRepository storeRepository) {
        this.memberService = memberService;
        this.storeRepository = storeRepository;
    }

    @PostMapping("/members/identify")
    public ResponseEntity<IdentifyMemberResponseDTO> identifyMember(@Valid @RequestBody IdentifyMemberRequestDTO request) {
        LOG.debug("REST request to identify Member : {}", request);
        validateCashierStoreActive();
        return ResponseEntity.ok(memberService.identifyMember(request));
    }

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
