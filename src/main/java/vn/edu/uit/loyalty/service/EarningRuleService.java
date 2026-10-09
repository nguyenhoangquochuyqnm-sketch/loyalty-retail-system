package vn.edu.uit.loyalty.service;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import vn.edu.uit.loyalty.service.dto.EarningRuleDTO;

/**
 * Service Interface for managing {@link vn.edu.uit.loyalty.domain.EarningRule}.
 */
public interface EarningRuleService {
    /**
     * Save a earningRule.
     *
     * @param earningRuleDTO the entity to save.
     * @return the persisted entity.
     */
    EarningRuleDTO save(EarningRuleDTO earningRuleDTO);

    /**
     * Updates a earningRule.
     *
     * @param earningRuleDTO the entity to update.
     * @return the persisted entity.
     */
    EarningRuleDTO update(EarningRuleDTO earningRuleDTO);

    /**
     * Partially updates a earningRule.
     *
     * @param earningRuleDTO the entity to update partially.
     * @return the persisted entity.
     */
    Optional<EarningRuleDTO> partialUpdate(EarningRuleDTO earningRuleDTO);

    /**
     * Get all the earningRules with eager load of many-to-many relationships.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    Page<EarningRuleDTO> findAllWithEagerRelationships(Pageable pageable);

    /**
     * Get the "id" earningRule.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<EarningRuleDTO> findOne(Long id);

    /**
     * Delete the "id" earningRule.
     *
     * @param id the id of the entity.
     */
    void delete(Long id);
}
