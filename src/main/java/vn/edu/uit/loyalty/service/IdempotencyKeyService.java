package vn.edu.uit.loyalty.service;

import java.util.List;
import java.util.Optional;
import vn.edu.uit.loyalty.service.dto.IdempotencyKeyDTO;

/**
 * Service Interface for managing {@link vn.edu.uit.loyalty.domain.IdempotencyKey}.
 */
public interface IdempotencyKeyService {
    /**
     * Save a idempotencyKey.
     *
     * @param idempotencyKeyDTO the entity to save.
     * @return the persisted entity.
     */
    IdempotencyKeyDTO save(IdempotencyKeyDTO idempotencyKeyDTO);

    /**
     * Updates a idempotencyKey.
     *
     * @param idempotencyKeyDTO the entity to update.
     * @return the persisted entity.
     */
    IdempotencyKeyDTO update(IdempotencyKeyDTO idempotencyKeyDTO);

    /**
     * Partially updates a idempotencyKey.
     *
     * @param idempotencyKeyDTO the entity to update partially.
     * @return the persisted entity.
     */
    Optional<IdempotencyKeyDTO> partialUpdate(IdempotencyKeyDTO idempotencyKeyDTO);

    /**
     * Get all the idempotencyKeys with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    List<IdempotencyKeyDTO> findAllWithEagerRelationships();

    /**
     * Get the "id" idempotencyKey.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<IdempotencyKeyDTO> findOne(Long id);

    /**
     * Delete the "id" idempotencyKey.
     *
     * @param id the id of the entity.
     */
    void delete(Long id);
}
