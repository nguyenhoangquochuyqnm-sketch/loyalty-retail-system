package vn.edu.uit.loyalty.service;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.jhipster.service.QueryService;
import vn.edu.uit.loyalty.domain.*; // for static metamodels
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.repository.MembershipTierRepository;
import vn.edu.uit.loyalty.service.criteria.MembershipTierCriteria;
import vn.edu.uit.loyalty.service.dto.MembershipTierDTO;
import vn.edu.uit.loyalty.service.mapper.MembershipTierMapper;

/**
 * Service for executing complex queries for {@link MembershipTier} entities in the database.
 * The main input is a {@link MembershipTierCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link List} of {@link MembershipTierDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class MembershipTierQueryService extends QueryService<MembershipTier> {

    private static final Logger LOG = LoggerFactory.getLogger(MembershipTierQueryService.class);

    private final MembershipTierRepository membershipTierRepository;

    private final MembershipTierMapper membershipTierMapper;

    public MembershipTierQueryService(MembershipTierRepository membershipTierRepository, MembershipTierMapper membershipTierMapper) {
        this.membershipTierRepository = membershipTierRepository;
        this.membershipTierMapper = membershipTierMapper;
    }

    /**
     * Return a {@link List} of {@link MembershipTierDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public List<MembershipTierDTO> findByCriteria(MembershipTierCriteria criteria) {
        LOG.debug("find by criteria : {}", criteria);
        final Specification<MembershipTier> specification = createSpecification(criteria);
        return membershipTierMapper.toDto(membershipTierRepository.findAll(specification));
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(MembershipTierCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<MembershipTier> specification = createSpecification(criteria);
        return membershipTierRepository.count(specification);
    }

    /**
     * Function to convert {@link MembershipTierCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<MembershipTier> createSpecification(MembershipTierCriteria criteria) {
        Specification<MembershipTier> specification = Specification.unrestricted();
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = specification.and(
                Specification.allOf(
                    Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : Specification.unrestricted(),
                    buildRangeSpecification(criteria.getId(), MembershipTier_.id),
                    buildStringSpecification(criteria.getName(), MembershipTier_.name),
                    buildRangeSpecification(criteria.getRankOrder(), MembershipTier_.rankOrder),
                    buildRangeSpecification(criteria.getThreshold(), MembershipTier_.threshold),
                    buildRangeSpecification(criteria.getPointMultiplier(), MembershipTier_.pointMultiplier),
                    buildRangeSpecification(criteria.getEvaluationMonths(), MembershipTier_.evaluationMonths),
                    buildStringSpecification(criteria.getBenefits(), MembershipTier_.benefits),
                    buildSpecification(criteria.getIsActive(), MembershipTier_.isActive),
                    buildRangeSpecification(criteria.getVersion(), MembershipTier_.version)
                )
            );
        }
        return specification;
    }
}
