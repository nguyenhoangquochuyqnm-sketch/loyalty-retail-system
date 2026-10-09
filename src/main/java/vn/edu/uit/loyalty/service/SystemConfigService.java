package vn.edu.uit.loyalty.service;

import java.util.List;
import java.util.Optional;
import vn.edu.uit.loyalty.service.dto.SystemConfigDTO;

/**
 * Service Interface for managing {@link vn.edu.uit.loyalty.domain.SystemConfig}.
 */
public interface SystemConfigService {
    /**
     * Save a systemConfig.
     *
     * @param systemConfigDTO the entity to save.
     * @return the persisted entity.
     */
    SystemConfigDTO save(SystemConfigDTO systemConfigDTO);

    /**
     * Updates a systemConfig.
     *
     * @param systemConfigDTO the entity to update.
     * @return the persisted entity.
     */
    SystemConfigDTO update(SystemConfigDTO systemConfigDTO);

    /**
     * Partially updates a systemConfig.
     *
     * @param systemConfigDTO the entity to update partially.
     * @return the persisted entity.
     */
    Optional<SystemConfigDTO> partialUpdate(SystemConfigDTO systemConfigDTO);

    /**
     * Get all the systemConfigs with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    List<SystemConfigDTO> findAllWithEagerRelationships();

    /**
     * Get the "id" systemConfig.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<SystemConfigDTO> findOne(Long id);

    /**
     * Delete the "id" systemConfig.
     *
     * @param id the id of the entity.
     */
    void delete(Long id);
}
