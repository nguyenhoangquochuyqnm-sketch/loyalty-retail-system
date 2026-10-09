package vn.edu.uit.loyalty.service;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import vn.edu.uit.loyalty.service.dto.LedgerDTO;

/**
 * Service Interface for managing {@link vn.edu.uit.loyalty.domain.Ledger}.
 */
public interface LedgerService {
    /**
     * Save a ledger.
     *
     * @param ledgerDTO the entity to save.
     * @return the persisted entity.
     */
    LedgerDTO save(LedgerDTO ledgerDTO);

    /**
     * Updates a ledger.
     *
     * @param ledgerDTO the entity to update.
     * @return the persisted entity.
     */
    LedgerDTO update(LedgerDTO ledgerDTO);

    /**
     * Partially updates a ledger.
     *
     * @param ledgerDTO the entity to update partially.
     * @return the persisted entity.
     */
    Optional<LedgerDTO> partialUpdate(LedgerDTO ledgerDTO);

    /**
     * Get all the ledgers with eager load of many-to-many relationships.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    Page<LedgerDTO> findAllWithEagerRelationships(Pageable pageable);

    /**
     * Get the "id" ledger.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<LedgerDTO> findOne(Long id);

    /**
     * Delete the "id" ledger.
     *
     * @param id the id of the entity.
     */
    void delete(Long id);
}
