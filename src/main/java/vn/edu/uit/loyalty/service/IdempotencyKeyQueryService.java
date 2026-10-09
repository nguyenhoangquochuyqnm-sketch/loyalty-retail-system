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
import vn.edu.uit.loyalty.domain.IdempotencyKey;
import vn.edu.uit.loyalty.repository.IdempotencyKeyRepository;
import vn.edu.uit.loyalty.service.criteria.IdempotencyKeyCriteria;
import vn.edu.uit.loyalty.service.dto.IdempotencyKeyDTO;
import vn.edu.uit.loyalty.service.mapper.IdempotencyKeyMapper;

/**
 * Service for executing complex queries for {@link IdempotencyKey} entities in the database.
 * The main input is a {@link IdempotencyKeyCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link List} of {@link IdempotencyKeyDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class IdempotencyKeyQueryService extends QueryService<IdempotencyKey> {

    private static final Logger LOG = LoggerFactory.getLogger(IdempotencyKeyQueryService.class);

    private final IdempotencyKeyRepository idempotencyKeyRepository;

    private final IdempotencyKeyMapper idempotencyKeyMapper;

    public IdempotencyKeyQueryService(IdempotencyKeyRepository idempotencyKeyRepository, IdempotencyKeyMapper idempotencyKeyMapper) {
        this.idempotencyKeyRepository = idempotencyKeyRepository;
        this.idempotencyKeyMapper = idempotencyKeyMapper;
    }

    /**
     * Return a {@link List} of {@link IdempotencyKeyDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public List<IdempotencyKeyDTO> findByCriteria(IdempotencyKeyCriteria criteria) {
        LOG.debug("find by criteria : {}", criteria);
        final Specification<IdempotencyKey> specification = createSpecification(criteria);
        return idempotencyKeyMapper.toDto(idempotencyKeyRepository.findAll(specification));
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(IdempotencyKeyCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<IdempotencyKey> specification = createSpecification(criteria);
        return idempotencyKeyRepository.count(specification);
    }

    /**
     * Function to convert {@link IdempotencyKeyCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<IdempotencyKey> createSpecification(IdempotencyKeyCriteria criteria) {
        Specification<IdempotencyKey> specification = Specification.unrestricted();
        specification = specification.and((root, query, builder) -> {
            if (Long.class != query.getResultType()) {
                root.fetch(IdempotencyKey_.member, JoinType.LEFT);
            }
            return null;
        });
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = specification.and(
                Specification.allOf(
                    Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : Specification.unrestricted(),
                    buildRangeSpecification(criteria.getId(), IdempotencyKey_.id),
                    buildStringSpecification(criteria.getIdKey(), IdempotencyKey_.idKey),
                    buildRangeSpecification(criteria.getCreatedAt(), IdempotencyKey_.createdAt),
                    buildRangeSpecification(criteria.getExpiresAt(), IdempotencyKey_.expiresAt),
                    buildSpecification(criteria.getMemberId(), root -> root.join(IdempotencyKey_.member, JoinType.LEFT).get(Member_.id))
                )
            );
        }
        return specification;
    }
}
