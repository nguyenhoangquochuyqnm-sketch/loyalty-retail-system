package vn.edu.uit.loyalty.service;

import java.util.Optional;
import vn.edu.uit.loyalty.service.dto.OtpVerificationDTO;

/**
 * Service Interface for managing {@link vn.edu.uit.loyalty.domain.OtpVerification}.
 */
public interface OtpVerificationService {
    /**
     * Save a otpVerification.
     *
     * @param otpVerificationDTO the entity to save.
     * @return the persisted entity.
     */
    OtpVerificationDTO save(OtpVerificationDTO otpVerificationDTO);

    /**
     * Updates a otpVerification.
     *
     * @param otpVerificationDTO the entity to update.
     * @return the persisted entity.
     */
    OtpVerificationDTO update(OtpVerificationDTO otpVerificationDTO);

    /**
     * Partially updates a otpVerification.
     *
     * @param otpVerificationDTO the entity to update partially.
     * @return the persisted entity.
     */
    Optional<OtpVerificationDTO> partialUpdate(OtpVerificationDTO otpVerificationDTO);

    /**
     * Get the "id" otpVerification.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<OtpVerificationDTO> findOne(Long id);

    /**
     * Delete the "id" otpVerification.
     *
     * @param id the id of the entity.
     */
    void delete(Long id);
}
