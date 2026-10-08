package vn.edu.uit.loyalty.service;

import java.util.List;
import java.util.Optional;
import vn.edu.uit.loyalty.service.dto.TierHistoryDTO;

/**
 * Service Interface for managing {@link vn.edu.uit.loyalty.domain.TierHistory}.
 */
public interface TierHistoryService {
    /**
     * Save a tierHistory.
     *
     * @param tierHistoryDTO the entity to save.
     * @return the persisted entity.
     */
    TierHistoryDTO save(TierHistoryDTO tierHistoryDTO);

    /**
     * Updates a tierHistory.
     *
     * @param tierHistoryDTO the entity to update.
     * @return the persisted entity.
     */
    TierHistoryDTO update(TierHistoryDTO tierHistoryDTO);

    /**
     * Partially updates a tierHistory.
     *
     * @param tierHistoryDTO the entity to update partially.
     * @return the persisted entity.
     */
    Optional<TierHistoryDTO> partialUpdate(TierHistoryDTO tierHistoryDTO);

    /**
     * Get all the tierHistories with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    List<TierHistoryDTO> findAllWithEagerRelationships();

    /**
     * Get the "id" tierHistory.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<TierHistoryDTO> findOne(Long id);

    /**
     * Delete the "id" tierHistory.
     *
     * @param id the id of the entity.
     */
    void delete(Long id);
}
