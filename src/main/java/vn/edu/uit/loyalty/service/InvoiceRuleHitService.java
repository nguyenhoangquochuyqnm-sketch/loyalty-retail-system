package vn.edu.uit.loyalty.service;

import java.util.List;
import java.util.Optional;
import vn.edu.uit.loyalty.service.dto.InvoiceRuleHitDTO;

/**
 * Service Interface for managing {@link vn.edu.uit.loyalty.domain.InvoiceRuleHit}.
 */
public interface InvoiceRuleHitService {
    /**
     * Save a invoiceRuleHit.
     *
     * @param invoiceRuleHitDTO the entity to save.
     * @return the persisted entity.
     */
    InvoiceRuleHitDTO save(InvoiceRuleHitDTO invoiceRuleHitDTO);

    /**
     * Updates a invoiceRuleHit.
     *
     * @param invoiceRuleHitDTO the entity to update.
     * @return the persisted entity.
     */
    InvoiceRuleHitDTO update(InvoiceRuleHitDTO invoiceRuleHitDTO);

    /**
     * Partially updates a invoiceRuleHit.
     *
     * @param invoiceRuleHitDTO the entity to update partially.
     * @return the persisted entity.
     */
    Optional<InvoiceRuleHitDTO> partialUpdate(InvoiceRuleHitDTO invoiceRuleHitDTO);

    /**
     * Get all the invoiceRuleHits with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    List<InvoiceRuleHitDTO> findAllWithEagerRelationships();

    /**
     * Get the "id" invoiceRuleHit.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<InvoiceRuleHitDTO> findOne(Long id);

    /**
     * Delete the "id" invoiceRuleHit.
     *
     * @param id the id of the entity.
     */
    void delete(Long id);
}
