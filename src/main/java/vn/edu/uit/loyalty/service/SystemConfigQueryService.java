package vn.edu.uit.loyalty.service;

import jakarta.persistence.criteria.JoinType;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.jhipster.service.QueryService;
import vn.edu.uit.loyalty.domain.*; // for static metamodels
import vn.edu.uit.loyalty.domain.SystemConfig;
import vn.edu.uit.loyalty.repository.SystemConfigRepository;
import vn.edu.uit.loyalty.service.criteria.SystemConfigCriteria;
import vn.edu.uit.loyalty.service.dto.SystemConfigDTO;
import vn.edu.uit.loyalty.service.mapper.SystemConfigMapper;

/**
 * Service for executing complex queries for {@link SystemConfig} entities in the database.
 * The main input is a {@link SystemConfigCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link List} of {@link SystemConfigDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class SystemConfigQueryService extends QueryService<SystemConfig> {

    private static final Logger LOG = LoggerFactory.getLogger(SystemConfigQueryService.class);

    private final SystemConfigRepository systemConfigRepository;

    private final SystemConfigMapper systemConfigMapper;

    public SystemConfigQueryService(SystemConfigRepository systemConfigRepository, SystemConfigMapper systemConfigMapper) {
        this.systemConfigRepository = systemConfigRepository;
        this.systemConfigMapper = systemConfigMapper;
    }

    /**
     * Return a {@link List} of {@link SystemConfigDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public List<SystemConfigDTO> findByCriteria(SystemConfigCriteria criteria) {
        LOG.debug("find by criteria : {}", criteria);
        final Specification<SystemConfig> specification = createSpecification(criteria);
        return systemConfigMapper.toDto(systemConfigRepository.findAll(specification));
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(SystemConfigCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<SystemConfig> specification = createSpecification(criteria);
        return systemConfigRepository.count(specification);
    }

    /**
     * Function to convert {@link SystemConfigCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<SystemConfig> createSpecification(SystemConfigCriteria criteria) {
        Specification<SystemConfig> specification = Specification.unrestricted();
        specification = specification.and((root, query, builder) -> {
            if (Long.class != query.getResultType()) {
                root.fetch(SystemConfig_.updatedBy, JoinType.LEFT);
            }
            return null;
        });
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = specification.and(
                Specification.allOf(
                    Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : Specification.unrestricted(),
                    buildRangeSpecification(criteria.getId(), SystemConfig_.id),
                    buildStringSpecification(criteria.getConfigKey(), SystemConfig_.configKey),
                    buildStringSpecification(criteria.getConfigValue(), SystemConfig_.configValue),
                    buildRangeSpecification(criteria.getUpdatedAt(), SystemConfig_.updatedAt),
                    buildSpecification(criteria.getUpdatedById(), root ->
                        root.join(SystemConfig_.updatedBy, JoinType.LEFT).get(UserAccount_.id)
                    )
                )
            );
        }
        return specification;
    }
}
