package vn.edu.uit.loyalty.web.rest;

import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.StoreManagerService;
import vn.edu.uit.loyalty.service.dto.request.AssignStoreManagerRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.CreateStoreManagerRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateAccountStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.AccountStatusResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.AssignStoreManagerResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreManagerResponseDTO;

@RestController
@RequestMapping({ "/api/v1/store-managers", "/api/store-managers" })
@PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")")
public class StoreManagerController {

    private static final Logger LOG = LoggerFactory.getLogger(StoreManagerController.class);

    @Autowired
    private StoreManagerService storeManagerService;

    @GetMapping({ "", "/" })
    public ResponseEntity<PageResponseDTO<StoreManagerResponseDTO>> getStoreManagers(
        @RequestParam(required = false) @Nullable String q,
        @RequestParam(required = false) @Nullable Boolean unassigned,
        @RequestParam(required = false) @Nullable String status,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        LOG.debug(
            "REST request to get StoreManagers - q: {}, unassigned: {}, status: {}, page: {}, size: {}",
            q,
            unassigned,
            status,
            page,
            size
        );
        return ResponseEntity.ok(storeManagerService.getStoreManagers(q, unassigned, status, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<StoreManagerResponseDTO> getStoreManager(@PathVariable("id") Long id) {
        LOG.debug("REST request to get StoreManager : {}", id);
        return ResponseEntity.ok(storeManagerService.getStoreManager(id));
    }

    @PostMapping({ "", "/" })
    public ResponseEntity<StoreManagerResponseDTO> createStoreManager(@Valid @RequestBody CreateStoreManagerRequestDTO request) {
        LOG.debug("REST request to create StoreManager : {}", request.email());
        return ResponseEntity.status(HttpStatus.CREATED).body(storeManagerService.createStoreManager(request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<AccountStatusResponseDTO> updateStoreManagerStatus(
        @PathVariable("id") Long id,
        @Valid @RequestBody UpdateAccountStatusRequestDTO request
    ) {
        LOG.debug("REST request to update StoreManager status : {}, {}", id, request);
        return ResponseEntity.ok(storeManagerService.updateStoreManagerStatus(id, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<AssignStoreManagerResponseDTO> assignStoreManager(
        @PathVariable("id") Long id,
        @Valid @RequestBody AssignStoreManagerRequestDTO request
    ) {
        LOG.debug("REST request to update StoreManager store assignment : {}, storeId: {}", id, request.storeId());
        return ResponseEntity.ok(storeManagerService.assignStoreManager(id, request));
    }
}
