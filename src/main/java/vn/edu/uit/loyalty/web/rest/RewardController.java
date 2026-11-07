package vn.edu.uit.loyalty.web.rest;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.RewardService;
import vn.edu.uit.loyalty.service.dto.request.CreateRewardRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateRewardRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateRewardStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateRewardStockRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RedeemResult;
import vn.edu.uit.loyalty.service.dto.response.RedeemRewardResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RewardResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RewardStatusResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RewardStockResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;

@RestController
@RequestMapping({ "/api/v1/rewards", "/api/rewards" })
public class RewardController {

    private static final Logger LOG = LoggerFactory.getLogger(RewardController.class);

    @Autowired
    private RewardService rewardService;

    @PostMapping
    @PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")")
    public ResponseEntity<RewardResponseDTO> createReward(@Valid @RequestBody CreateRewardRequestDTO request) {
        LOG.debug("REST request to create Reward : {}", request);

        return ResponseEntity.status(HttpStatus.CREATED).body(rewardService.createReward(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")")
    public ResponseEntity<RewardResponseDTO> updateReward(@PathVariable("id") Long id, @Valid @RequestBody UpdateRewardRequestDTO request) {
        LOG.debug("REST request to update Reward : {}, {}", id, request);
        return ResponseEntity.ok(rewardService.updateReward(id, request));
    }

    @PatchMapping("/{id}/stock")
    @PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")")
    public ResponseEntity<RewardStockResponseDTO> updateRewardStock(
        @PathVariable("id") Long id,
        @Valid @RequestBody UpdateRewardStockRequestDTO request
    ) {
        LOG.debug("REST request to update Reward stock : {}, {}", id, request);
        return ResponseEntity.ok(rewardService.updateRewardStock(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")")
    public ResponseEntity<RewardStatusResponseDTO> updateRewardStatus(
        @PathVariable("id") Long id,
        @Valid @RequestBody UpdateRewardStatusRequestDTO request
    ) {
        LOG.debug("REST request to update Reward status : {}, {}", id, request);
        return ResponseEntity.ok(rewardService.updateRewardStatus(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")")
    public ResponseEntity<Void> deleteReward(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete Reward : {}", id);
        rewardService.deleteReward(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping({ "", "/" })
    @PreAuthorize("hasAnyAuthority(\"" + AuthoritiesConstants.ADMIN + "\", \"" + AuthoritiesConstants.CUSTOMER + "\")")
    public ResponseEntity<PageResponseDTO<RewardResponseDTO>> getAllRewards(
        @RequestParam(required = false, defaultValue = "ACTIVE") String status,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        LOG.debug("REST request to get Rewards - status: {}, page: {}, size: {}", status, page, size);
        PageResponseDTO<RewardResponseDTO> response = rewardService.getRewards(status, page, size);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/redeem")
    @PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.CUSTOMER + "\")")
    public ResponseEntity<RedeemRewardResponseDTO> redeemReward(
        @PathVariable("id") Long id,
        @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey
    ) {
        LOG.debug("REST request to redeem Reward : {}, idempotencyKey: {}", id, idempotencyKey);

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.IDEMPOTENCY_KEY_REQUIRED);
        }

        RedeemResult result = rewardService.redeemReward(id, idempotencyKey);
        return ResponseEntity.status(result.isReplay() ? HttpStatus.OK : HttpStatus.CREATED).body(result.response());
    }
}
