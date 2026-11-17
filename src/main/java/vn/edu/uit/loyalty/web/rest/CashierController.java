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
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.CashierService;
import vn.edu.uit.loyalty.service.dto.request.CreateCashierRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateAccountStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateCashierRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.AccountStatusResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.CashierResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;

@RestController
@RequestMapping({ "/api/v1/cashiers", "/api/cashiers" })
@PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.STORE_MANAGER + "\")")
public class CashierController {

    private static final Logger LOG = LoggerFactory.getLogger(CashierController.class);

    @Autowired
    private CashierService cashierService;

    @GetMapping({ "", "/" })
    public ResponseEntity<PageResponseDTO<CashierResponseDTO>> getCashiers(
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        LOG.debug("REST request to get Cashiers - page: {}, size: {}", page, size);
        return ResponseEntity.ok(cashierService.getCashiers(page, size));
    }

    @PostMapping({ "", "/" })
    public ResponseEntity<CashierResponseDTO> createCashier(@Valid @RequestBody CreateCashierRequestDTO request) {
        LOG.debug("REST request to create Cashier : {}", request.email());
        return ResponseEntity.status(HttpStatus.CREATED).body(cashierService.createCashier(request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<CashierResponseDTO> updateCashier(
        @PathVariable("id") Long id,
        @Valid @RequestBody UpdateCashierRequestDTO request
    ) {
        LOG.debug("REST request to update Cashier : {}, {}", id, request);
        return ResponseEntity.ok(cashierService.updateCashier(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<AccountStatusResponseDTO> updateCashierStatus(
        @PathVariable("id") Long id,
        @Valid @RequestBody UpdateAccountStatusRequestDTO request
    ) {
        LOG.debug("REST request to update Cashier status : {}, {}", id, request);
        return ResponseEntity.ok(cashierService.updateCashierStatus(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCashier(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete Cashier : {}", id);
        cashierService.deleteCashier(id);
        return ResponseEntity.noContent().build();
    }
}
