package vn.edu.uit.loyalty.service;

import java.util.List;
import java.util.Optional;
import vn.edu.uit.loyalty.service.dto.InvoiceItemDTO;

/**
 * Service Interface for managing {@link vn.edu.uit.loyalty.domain.InvoiceItem}.
 */
public interface InvoiceItemService {
    /**
     * Save a invoiceItem.
     *
     * @param invoiceItemDTO the entity to save.
     * @return the persisted entity.
     */
    InvoiceItemDTO save(InvoiceItemDTO invoiceItemDTO);

    /**
     * Updates a invoiceItem.
     *
     * @param invoiceItemDTO the entity to update.
     * @return the persisted entity.
     */
    InvoiceItemDTO update(InvoiceItemDTO invoiceItemDTO);

    /**
     * Partially updates a invoiceItem.
     *
     * @param invoiceItemDTO the entity to update partially.
     * @return the persisted entity.
     */
    Optional<InvoiceItemDTO> partialUpdate(InvoiceItemDTO invoiceItemDTO);

    /**
     * Get all the invoiceItems with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    List<InvoiceItemDTO> findAllWithEagerRelationships();

    /**
     * Get the "id" invoiceItem.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<InvoiceItemDTO> findOne(Long id);

    /**
     * Delete the "id" invoiceItem.
     *
     * @param id the id of the entity.
     */
    void delete(Long id);
}
