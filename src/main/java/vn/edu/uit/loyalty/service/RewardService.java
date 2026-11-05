package vn.edu.uit.loyalty.service;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Reward;
import vn.edu.uit.loyalty.domain.enumeration.RewardStatus;
import vn.edu.uit.loyalty.repository.RewardRepository;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RewardResponseDTO;

@Service
public class RewardService {

    private static final Logger LOG = LoggerFactory.getLogger(RewardService.class);

    @Autowired
    private RewardRepository rewardRepository;

    @Transactional(readOnly = true)
    public PageResponseDTO<RewardResponseDTO> getRewards(String status, int page, int size) {
        LOG.debug("Request to get Rewards - status: {}, page: {}, size: {}", status, page, size);

        int pageNumber = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), 100);

        boolean isAdmin = SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN);

        RewardStatus rewardStatus = RewardStatus.ACTIVE;
        if (status != null && !status.isBlank()) {
            String statusUpper = status.trim().toUpperCase();
            if ("ACTIVE".equals(statusUpper)) {
                rewardStatus = RewardStatus.ACTIVE;
            } else if ("INACTIVE".equals(statusUpper)) {
                if (!isAdmin) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "FORBIDDEN");
                }
                rewardStatus = RewardStatus.INACTIVE;
            } else {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "INVALID_STATUS");
            }
        }

        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize, Sort.by(Sort.Direction.ASC, "id"));
        Page<Reward> rewardPage = rewardRepository.findByStatus(rewardStatus, pageable);

        List<RewardResponseDTO> dtoList = rewardPage
            .getContent()
            .stream()
            .map(reward -> RewardResponseDTO.fromEntity(reward, isAdmin))
            .toList();

        return PageResponseDTO.of(dtoList, pageNumber, pageSize, rewardPage.getTotalElements(), rewardPage.getTotalPages());
    }
}
