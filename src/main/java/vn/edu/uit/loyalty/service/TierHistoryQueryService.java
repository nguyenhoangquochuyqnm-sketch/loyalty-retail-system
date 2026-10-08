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
import vn.edu.uit.loyalty.domain.TierHistory;
import vn.edu.uit.loyalty.repository.TierHistoryRepository;
import vn.edu.uit.loyalty.service.criteria.TierHistoryCriteria;
import vn.edu.uit.loyalty.service.dto.TierHistoryDTO;
import vn.edu.uit.loyalty.service.mapper.TierHistoryMapper;

/**
 * Service for executing complex queries for {@link TierHistory} entities in the database.
 * The main input is a {@link TierHistoryCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link List} of {@link TierHistoryDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class TierHistoryQueryService extends QueryService<TierHistory> {

    private static final Logger LOG = LoggerFactory.getLogger(TierHistoryQueryService.class);

    private final TierHistoryRepository tierHistoryRepository;

    private final TierHistoryMapper tierHistoryMapper;

    public TierHistoryQueryService(TierHistoryRepository tierHistoryRepository, TierHistoryMapper tierHistoryMapper) {
        this.tierHistoryRepository = tierHistoryRepository;
        this.tierHistoryMapper = tierHistoryMapper;
    }

    /**
     * Return a {@link List} of {@link TierHistoryDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public List<TierHistoryDTO> findByCriteria(TierHistoryCriteria criteria) {
        LOG.debug("find by criteria : {}", criteria);
        final Specification<TierHistory> specification = createSpecification(criteria);
        return tierHistoryMapper.toDto(tierHistoryRepository.findAll(specification));
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(TierHistoryCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<TierHistory> specification = createSpecification(criteria);
        return tierHistoryRepository.count(specification);
    }

    /**
     * Function to convert {@link TierHistoryCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<TierHistory> createSpecification(TierHistoryCriteria criteria) {
        Specification<TierHistory> specification = Specification.unrestricted();
        specification = specification.and((root, query, builder) -> {
            if (Long.class != query.getResultType()) {
                root.fetch(TierHistory_.member, JoinType.LEFT);
                root.fetch(TierHistory_.fromTier, JoinType.LEFT);
                root.fetch(TierHistory_.toTier, JoinType.LEFT);
            }
            return null;
        });
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = specification.and(
                Specification.allOf(
                    Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : Specification.unrestricted(),
                    buildRangeSpecification(criteria.getId(), TierHistory_.id),
                    buildSpecification(criteria.getReason(), TierHistory_.reason),
                    buildRangeSpecification(criteria.getPeriodSpending(), TierHistory_.periodSpending),
                    buildRangeSpecification(criteria.getChangedAt(), TierHistory_.changedAt),
                    buildSpecification(criteria.getMemberId(), root -> root.join(TierHistory_.member, JoinType.LEFT).get(Member_.id)),
                    buildSpecification(criteria.getFromTierId(), root ->
                        root.join(TierHistory_.fromTier, JoinType.LEFT).get(MembershipTier_.id)
                    ),
                    buildSpecification(criteria.getToTierId(), root ->
                        root.join(TierHistory_.toTier, JoinType.LEFT).get(MembershipTier_.id)
                    )
                )
            );
        }
        return specification;
    }
}
