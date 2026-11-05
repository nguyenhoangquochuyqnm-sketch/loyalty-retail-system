package vn.edu.uit.loyalty.web.rest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.RewardService;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RewardResponseDTO;

@RestController
@RequestMapping({ "/api/v1/rewards", "/api/rewards" })
public class RewardController {

    private static final Logger LOG = LoggerFactory.getLogger(RewardController.class);

    @Autowired
    private RewardService rewardService;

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
}
