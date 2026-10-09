package vn.edu.uit.loyalty.service;

import java.util.Optional;
import vn.edu.uit.loyalty.service.dto.LedgerAllocationDTO;

/**
 * Service Interface for managing {@link vn.edu.uit.loyalty.domain.LedgerAllocation}.
 */
public interface LedgerAllocationService {
    /**
     * Save a ledgerAllocation.
     *
     * @param ledgerAllocationDTO the entity to save.
     * @return the persisted entity.
     */
    LedgerAllocationDTO save(LedgerAllocationDTO ledgerAllocationDTO);

    /**
     * Updates a ledgerAllocation.
     *
     * @param ledgerAllocationDTO the entity to update.
     * @return the persisted entity.
     */
    LedgerAllocationDTO update(LedgerAllocationDTO ledgerAllocationDTO);

    /**
     * Partially updates a ledgerAllocation.
     *
     * @param ledgerAllocationDTO the entity to update partially.
     * @return the persisted entity.
     */
    Optional<LedgerAllocationDTO> partialUpdate(LedgerAllocationDTO ledgerAllocationDTO);

    /**
     * Get the "id" ledgerAllocation.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<LedgerAllocationDTO> findOne(Long id);

    /**
     * Delete the "id" ledgerAllocation.
     *
     * @param id the id of the entity.
     */
    void delete(Long id);
}
