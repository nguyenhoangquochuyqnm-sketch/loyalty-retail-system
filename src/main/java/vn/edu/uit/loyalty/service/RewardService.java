package vn.edu.uit.loyalty.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.IdempotencyKey;
import vn.edu.uit.loyalty.domain.Reward;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.Wallet;
import vn.edu.uit.loyalty.domain.enumeration.RewardStatus;
import vn.edu.uit.loyalty.domain.enumeration.VoucherStatus;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.IdempotencyKeyRepository;
import vn.edu.uit.loyalty.repository.RewardRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.repository.VoucherRepository;
import vn.edu.uit.loyalty.repository.WalletRepository;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.security.SecurityUtils;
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
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@Service
public class RewardService {

    private static final Logger LOG = LoggerFactory.getLogger(RewardService.class);

    @Autowired
    private RewardRepository rewardRepository;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private IdempotencyKeyRepository idempotencyKeyRepository;

    @Autowired
    private VoucherRepository voucherRepository;

    @Autowired
    private LedgerService ledgerService;

    @Autowired
    private ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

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

    @Transactional
    public RedeemResult redeemReward(Long id, String idempotencyKey) {
        Long memberId = SecurityUtils.getCurrentUserMemberId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
        );

        Wallet wallet = this.walletRepository
            .findForUpdateByMemberId(memberId)
            .orElseThrow(() -> new ResourceNotFoundException("Wallet not found with memberId: " + memberId));

        Instant now = Instant.now();

        Optional<IdempotencyKey> existingKey = this.idempotencyKeyRepository.findByIdKeyAndMemberIdAndExpiresAtAfter(
            idempotencyKey,
            memberId,
            now
        );
        if (existingKey.isPresent()) {
            RedeemRewardResponseDTO snapshot = objectMapper.readValue(
                existingKey.orElseThrow().getResponseSnapshot(),
                RedeemRewardResponseDTO.class
            );
            return new RedeemResult(snapshot, true);
        }

        Reward reward = this.rewardRepository
            .findForUpdateByIdAndStatus(id, RewardStatus.ACTIVE)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorConstants.REWARD_NOT_FOUND));

        if (wallet.getBalanceCache() == null || wallet.getBalanceCache() < reward.getPointsRequired()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.INSUFFICIENT_POINTS);
        }

        if (reward.getStockQuantity() == null || reward.getStockQuantity() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.OUT_OF_STOCK);
        }

        wallet.deductPoints(reward.getPointsRequired());
        this.walletRepository.save(wallet);

        reward.setStockQuantity(reward.getStockQuantity() - 1);
        this.rewardRepository.save(reward);

        Instant expiryDate = now.plus(reward.getValidityDays(), ChronoUnit.DAYS);
        Voucher voucher = Voucher.builder()
            .code(UUID.randomUUID())
            .reward(reward)
            .member(wallet.getMember())
            .discountType(reward.getDiscountType())
            .discountValue(reward.getDiscountValue())
            .minInvoiceAmount(reward.getMinInvoiceAmount())
            .status(VoucherStatus.ACTIVE)
            .issuedAt(now)
            .expiryDate(expiryDate)
            .idempotencyKey(idempotencyKey)
            .build();
        voucher = this.voucherRepository.save(voucher);

        this.ledgerService.createRedeemEntryWithFifoAllocation(wallet, voucher, reward.getPointsRequired(), now);

        RedeemRewardResponseDTO response = new RedeemRewardResponseDTO(
            voucher.getId(),
            voucher.getCode().toString(),
            voucher.getExpiryDate(),
            reward.getPointsRequired()
        );

        IdempotencyKey newKey = IdempotencyKey.builder()
            .idKey(idempotencyKey)
            .member(wallet.getMember())
            .responseSnapshot(objectMapper.writeValueAsString(response))
            .createdAt(now)
            .expiresAt(now.plus(24, ChronoUnit.HOURS))
            .build();
        this.idempotencyKeyRepository.save(newKey);

        return new RedeemResult(response, false);
    }

    @Transactional
    public RewardResponseDTO createReward(CreateRewardRequestDTO request) {
        LOG.debug("Request to create Reward : {}", request);

        if (request.name() != null && rewardRepository.existsByNameIgnoreCase(request.name())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_NAME);
        }

        Reward reward = Reward.builder()
            .name(request.name())
            .description(request.description())
            .discountType(request.discountType())
            .discountValue(request.discountValue())
            .minInvoiceAmount(request.minInvoiceAmount())
            .pointsRequired(request.pointsRequired())
            .stockQuantity(request.stockQuantity())
            .validityDays(request.validityDays())
            .status(RewardStatus.ACTIVE)
            .build();

        try {
            return RewardResponseDTO.fromEntity(this.rewardRepository.saveAndFlush(reward), true);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_NAME);
        }
    }

    @Transactional
    public RewardResponseDTO updateReward(Long id, UpdateRewardRequestDTO request) {
        LOG.debug("Request to update Reward : {}, {}", id, request);

        Reward reward = this.rewardRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Reward", id));

        long currentVersion = reward.getVersion() != null ? reward.getVersion() : 0L;
        if (currentVersion != request.version()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.VERSION_CONFLICT);
        }

        if (request.name() != null && this.rewardRepository.existsByNameIgnoreCaseAndIdNot(request.name(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_NAME);
        }

        reward.setName(request.name());
        reward.setDescription(request.description());
        reward.setDiscountType(request.discountType());
        reward.setDiscountValue(request.discountValue());
        reward.setMinInvoiceAmount(request.minInvoiceAmount());
        reward.setPointsRequired(request.pointsRequired());
        reward.setValidityDays(request.validityDays());

        try {
            return RewardResponseDTO.fromEntity(this.rewardRepository.saveAndFlush(reward), true);
        } catch (ConcurrencyFailureException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.VERSION_CONFLICT);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_NAME);
        }
    }

    @Transactional
    public RewardStockResponseDTO updateRewardStock(Long id, UpdateRewardStockRequestDTO request) {
        LOG.debug("Request to update Reward stock : {}, {}", id, request);

        Reward reward = this.rewardRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Reward", id));

        long currentVersion = reward.getVersion() != null ? reward.getVersion() : 0L;
        if (currentVersion != request.version()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.VERSION_CONFLICT);
        }

        int previousQuantity = reward.getStockQuantity();
        int newQuantity = previousQuantity + request.delta();
        if (newQuantity < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.NEGATIVE_STOCK);
        }

        reward.setStockQuantity(newQuantity);

        Reward saved;
        try {
            saved = this.rewardRepository.saveAndFlush(reward);
        } catch (ConcurrencyFailureException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.VERSION_CONFLICT);
        }

        UserAccount actor = SecurityUtils.getCurrentUserId().flatMap(this.userAccountRepository::findById).orElse(null);

        AuditLog auditLog = AuditLog.builder()
            .action("REWARD_STOCK_UPDATED")
            .entityType("REWARD")
            .entityId(reward.getId())
            .oldValue(String.valueOf(previousQuantity))
            .newValue(String.valueOf(newQuantity))
            .reason(request.reason())
            .createdAt(Instant.now())
            .actor(actor)
            .build();

        this.auditLogRepository.save(auditLog);

        return new RewardStockResponseDTO(saved.getId(), saved.getStockQuantity(), previousQuantity, saved.getVersion());
    }

    @Transactional
    public RewardStatusResponseDTO updateRewardStatus(Long id, UpdateRewardStatusRequestDTO request) {
        LOG.debug("Request to update Reward status : {}, {}", id, request);

        Reward reward = this.rewardRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Reward", id));

        RewardStatus previousStatus = reward.getStatus();
        reward.setStatus(request.status());

        Reward saved = this.rewardRepository.saveAndFlush(reward);

        UserAccount actor = SecurityUtils.getCurrentUserId().flatMap(this.userAccountRepository::findById).orElse(null);

        AuditLog auditLog = AuditLog.builder()
            .action("REWARD_STATUS_UPDATED")
            .entityType("REWARD")
            .entityId(reward.getId())
            .oldValue(previousStatus.name())
            .newValue(request.status() != null ? request.status().name() : null)
            .createdAt(Instant.now())
            .actor(actor)
            .build();

        this.auditLogRepository.save(auditLog);

        return new RewardStatusResponseDTO(saved.getId(), saved.getStatus());
    }

    @Transactional
    public void deleteReward(Long id) {
        LOG.debug("Request to delete Reward : {}", id);

        Reward reward = this.rewardRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Reward", id));

        if (this.voucherRepository.existsByRewardId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.HAS_REDEMPTION_HISTORY);
        }

        UserAccount actor = SecurityUtils.getCurrentUserId().flatMap(this.userAccountRepository::findById).orElse(null);

        AuditLog auditLog = AuditLog.builder()
            .action("REWARD_DELETED")
            .entityType("REWARD")
            .entityId(reward.getId())
            .oldValue(reward.getName())
            .createdAt(Instant.now())
            .actor(actor)
            .build();

        this.auditLogRepository.save(auditLog);

        this.rewardRepository.delete(reward);
    }
}
