package vn.edu.uit.loyalty.service;

import java.util.List;
import java.util.Optional;
import vn.edu.uit.loyalty.service.dto.RefreshTokenDTO;

/**
 * Service Interface for managing {@link vn.edu.uit.loyalty.domain.RefreshToken}.
 */
public interface RefreshTokenService {
    /**
     * Save a refreshToken.
     *
     * @param refreshTokenDTO the entity to save.
     * @return the persisted entity.
     */
    RefreshTokenDTO save(RefreshTokenDTO refreshTokenDTO);

    /**
     * Updates a refreshToken.
     *
     * @param refreshTokenDTO the entity to update.
     * @return the persisted entity.
     */
    RefreshTokenDTO update(RefreshTokenDTO refreshTokenDTO);

    /**
     * Partially updates a refreshToken.
     *
     * @param refreshTokenDTO the entity to update partially.
     * @return the persisted entity.
     */
    Optional<RefreshTokenDTO> partialUpdate(RefreshTokenDTO refreshTokenDTO);

    /**
     * Get all the refreshTokens with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    List<RefreshTokenDTO> findAllWithEagerRelationships();

    /**
     * Get the "id" refreshToken.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<RefreshTokenDTO> findOne(Long id);

    /**
     * Delete the "id" refreshToken.
     *
     * @param id the id of the entity.
     */
    void delete(Long id);
}
