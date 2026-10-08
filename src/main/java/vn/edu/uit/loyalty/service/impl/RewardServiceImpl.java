package vn.edu.uit.loyalty.service.impl;

import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.Reward;
import vn.edu.uit.loyalty.repository.RewardRepository;
import vn.edu.uit.loyalty.service.RewardService;
import vn.edu.uit.loyalty.service.dto.RewardDTO;
import vn.edu.uit.loyalty.service.mapper.RewardMapper;

/**
 * Service Implementation for managing {@link vn.edu.uit.loyalty.domain.Reward}.
 */
@Service
@Transactional
public class RewardServiceImpl implements RewardService {

    private static final Logger LOG = LoggerFactory.getLogger(RewardServiceImpl.class);

    private final RewardRepository rewardRepository;

    private final RewardMapper rewardMapper;

    public RewardServiceImpl(RewardRepository rewardRepository, RewardMapper rewardMapper) {
        this.rewardRepository = rewardRepository;
        this.rewardMapper = rewardMapper;
    }

    @Override
    public RewardDTO save(RewardDTO rewardDTO) {
        LOG.debug("Request to save Reward : {}", rewardDTO);
        Reward reward = rewardMapper.toEntity(rewardDTO);
        reward = rewardRepository.save(reward);
        return rewardMapper.toDto(reward);
    }

    @Override
    public RewardDTO update(RewardDTO rewardDTO) {
        LOG.debug("Request to update Reward : {}", rewardDTO);
        Reward reward = rewardMapper.toEntity(rewardDTO);
        reward = rewardRepository.save(reward);
        return rewardMapper.toDto(reward);
    }

    @Override
    public Optional<RewardDTO> partialUpdate(RewardDTO rewardDTO) {
        LOG.debug("Request to partially update Reward : {}", rewardDTO);

        return rewardRepository
            .findById(rewardDTO.getId())
            .map(existingReward -> {
                rewardMapper.partialUpdate(existingReward, rewardDTO);

                return existingReward;
            })
            .map(rewardRepository::save)
            .map(rewardMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RewardDTO> findOne(Long id) {
        LOG.debug("Request to get Reward : {}", id);
        return rewardRepository.findById(id).map(rewardMapper::toDto);
    }

    @Override
    public void delete(Long id) {
        LOG.debug("Request to delete Reward : {}", id);
        rewardRepository.deleteById(id);
    }
}
