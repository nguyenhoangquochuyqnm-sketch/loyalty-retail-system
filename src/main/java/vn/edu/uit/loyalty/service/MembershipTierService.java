package vn.edu.uit.loyalty.service;

import java.util.Optional;
import vn.edu.uit.loyalty.service.dto.MembershipTierDTO;

/**
 * Service Interface for managing {@link vn.edu.uit.loyalty.domain.MembershipTier}.
 */
public interface MembershipTierService {
    /**
     * Save a membershipTier.
     *
     * @param membershipTierDTO the entity to save.
     * @return the persisted entity.
     */
    MembershipTierDTO save(MembershipTierDTO membershipTierDTO);

    /**
     * Updates a membershipTier.
     *
     * @param membershipTierDTO the entity to update.
     * @return the persisted entity.
     */
    MembershipTierDTO update(MembershipTierDTO membershipTierDTO);

    /**
     * Partially updates a membershipTier.
     *
     * @param membershipTierDTO the entity to update partially.
     * @return the persisted entity.
     */
    Optional<MembershipTierDTO> partialUpdate(MembershipTierDTO membershipTierDTO);

    /**
     * Get the "id" membershipTier.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<MembershipTierDTO> findOne(Long id);

    /**
     * Delete the "id" membershipTier.
     *
     * @param id the id of the entity.
     */
    void delete(Long id);
}
