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
import vn.edu.uit.loyalty.domain.RefreshToken;
import vn.edu.uit.loyalty.repository.RefreshTokenRepository;
import vn.edu.uit.loyalty.service.criteria.RefreshTokenCriteria;
import vn.edu.uit.loyalty.service.dto.RefreshTokenDTO;
import vn.edu.uit.loyalty.service.mapper.RefreshTokenMapper;

/**
 * Service for executing complex queries for {@link RefreshToken} entities in the database.
 * The main input is a {@link RefreshTokenCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link List} of {@link RefreshTokenDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class RefreshTokenQueryService extends QueryService<RefreshToken> {

    private static final Logger LOG = LoggerFactory.getLogger(RefreshTokenQueryService.class);

    private final RefreshTokenRepository refreshTokenRepository;

    private final RefreshTokenMapper refreshTokenMapper;

    public RefreshTokenQueryService(RefreshTokenRepository refreshTokenRepository, RefreshTokenMapper refreshTokenMapper) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshTokenMapper = refreshTokenMapper;
    }

    /**
     * Return a {@link List} of {@link RefreshTokenDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public List<RefreshTokenDTO> findByCriteria(RefreshTokenCriteria criteria) {
        LOG.debug("find by criteria : {}", criteria);
        final Specification<RefreshToken> specification = createSpecification(criteria);
        return refreshTokenMapper.toDto(refreshTokenRepository.findAll(specification));
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(RefreshTokenCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<RefreshToken> specification = createSpecification(criteria);
        return refreshTokenRepository.count(specification);
    }

    /**
     * Function to convert {@link RefreshTokenCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<RefreshToken> createSpecification(RefreshTokenCriteria criteria) {
        Specification<RefreshToken> specification = Specification.unrestricted();
        specification = specification.and((root, query, builder) -> {
            if (Long.class != query.getResultType()) {
                root.fetch(RefreshToken_.user, JoinType.LEFT);
            }
            return null;
        });
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = specification.and(
                Specification.allOf(
                    Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : Specification.unrestricted(),
                    buildRangeSpecification(criteria.getId(), RefreshToken_.id),
                    buildStringSpecification(criteria.getTokenHash(), RefreshToken_.tokenHash),
                    buildRangeSpecification(criteria.getExpiresAt(), RefreshToken_.expiresAt),
                    buildRangeSpecification(criteria.getRevokedAt(), RefreshToken_.revokedAt),
                    buildSpecification(criteria.getUserId(), root -> root.join(RefreshToken_.user, JoinType.LEFT).get(UserAccount_.id))
                )
            );
        }
        return specification;
    }
}
