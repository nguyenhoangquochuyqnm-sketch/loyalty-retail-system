package vn.edu.uit.loyalty.service;

import java.util.Optional;
import vn.edu.uit.loyalty.service.dto.RewardDTO;

/**
 * Service Interface for managing {@link vn.edu.uit.loyalty.domain.Reward}.
 */
public interface RewardService {
    /**
     * Save a reward.
     *
     * @param rewardDTO the entity to save.
     * @return the persisted entity.
     */
    RewardDTO save(RewardDTO rewardDTO);

    /**
     * Updates a reward.
     *
     * @param rewardDTO the entity to update.
     * @return the persisted entity.
     */
    RewardDTO update(RewardDTO rewardDTO);

    /**
     * Partially updates a reward.
     *
     * @param rewardDTO the entity to update partially.
     * @return the persisted entity.
     */
    Optional<RewardDTO> partialUpdate(RewardDTO rewardDTO);

    /**
     * Get the "id" reward.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<RewardDTO> findOne(Long id);

    /**
     * Delete the "id" reward.
     *
     * @param id the id of the entity.
     */
    void delete(Long id);
}
