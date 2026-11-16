package vn.edu.uit.loyalty.web.rest;

import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.StoreService;
import vn.edu.uit.loyalty.service.dto.request.CreateStoreRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreListItemResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreResponseDTO;

/**
 * REST controller for managing {@link vn.edu.uit.loyalty.domain.Store}.
 */
@RestController
@RequestMapping({ "/api/v1/stores", "/api/stores" })
@PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")")
public class StoreController {

    private static final Logger LOG = LoggerFactory.getLogger(StoreController.class);

    private final StoreService storeService;

    public StoreController(StoreService storeService) {
        this.storeService = storeService;
    }

    /**
     * {@code GET /stores} : get a paginated list of stores with manager summary and cashier count.
     */
    @GetMapping({ "", "/" })
    public ResponseEntity<PageResponseDTO<StoreListItemResponseDTO>> getStores(
        @RequestParam(required = false) @Nullable Boolean hasManager,
        @RequestParam(required = false) @Nullable String status,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        LOG.debug("REST request to get Stores - hasManager: {}, status: {}, page: {}, size: {}", hasManager, status, page, size);
        return ResponseEntity.ok(storeService.getStores(hasManager, status, page, size));
    }

    /**
     * {@code POST /stores} : create a new active store and optionally assign an active manager.
     */
    @PostMapping({ "", "/" })
    public ResponseEntity<StoreResponseDTO> createStore(@Valid @RequestBody CreateStoreRequestDTO request) {
        LOG.debug("REST request to create Store : {}", request);
        return ResponseEntity.status(HttpStatus.CREATED).body(storeService.createStore(request));
    }
}
