package vn.edu.uit.loyalty.web.rest;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.MembershipTierService;
import vn.edu.uit.loyalty.service.dto.request.CreateMembershipTierRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateMembershipTierRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.DataResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.MembershipTierResponseDTO;

@RestController
@RequestMapping({ "/api/v1/membership-tiers", "/api/membership-tiers" })
public class MembershipTierController {

    private static final Logger LOG = LoggerFactory.getLogger(MembershipTierController.class);

    @Autowired
    private MembershipTierService membershipTierService;

    @GetMapping({ "", "/" })
    @PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")")
    public ResponseEntity<DataResponseDTO<MembershipTierResponseDTO>> getAllMembershipTiers() {
        LOG.debug("REST request to get all MembershipTiers for admin");
        return ResponseEntity.ok(membershipTierService.getAllMembershipTiers());
    }

    @PostMapping({ "", "/" })
    @PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")")
    public ResponseEntity<MembershipTierResponseDTO> createMembershipTier(@Valid @RequestBody CreateMembershipTierRequestDTO request) {
        LOG.debug("REST request to create MembershipTier : {}", request);
        MembershipTierResponseDTO created = membershipTierService.createMembershipTier(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")")
    public ResponseEntity<MembershipTierResponseDTO> updateMembershipTier(
        @PathVariable("id") Long id,
        @Valid @RequestBody UpdateMembershipTierRequestDTO request
    ) {
        LOG.debug("REST request to update MembershipTier : {}, {}", id, request);
        MembershipTierResponseDTO updated = membershipTierService.updateMembershipTier(id, request);
        return ResponseEntity.ok(updated);
    }
}
