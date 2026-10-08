package vn.edu.uit.loyalty.service;

import jakarta.persistence.criteria.JoinType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.jhipster.service.QueryService;
import vn.edu.uit.loyalty.domain.*; // for static metamodels
import vn.edu.uit.loyalty.domain.EarningRule;
import vn.edu.uit.loyalty.repository.EarningRuleRepository;
import vn.edu.uit.loyalty.service.criteria.EarningRuleCriteria;
import vn.edu.uit.loyalty.service.dto.EarningRuleDTO;
import vn.edu.uit.loyalty.service.mapper.EarningRuleMapper;

/**
 * Service for executing complex queries for {@link EarningRule} entities in the database.
 * The main input is a {@link EarningRuleCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link Page} of {@link EarningRuleDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class EarningRuleQueryService extends QueryService<EarningRule> {

    private static final Logger LOG = LoggerFactory.getLogger(EarningRuleQueryService.class);

    private final EarningRuleRepository earningRuleRepository;

    private final EarningRuleMapper earningRuleMapper;

    public EarningRuleQueryService(EarningRuleRepository earningRuleRepository, EarningRuleMapper earningRuleMapper) {
        this.earningRuleRepository = earningRuleRepository;
        this.earningRuleMapper = earningRuleMapper;
    }

    /**
     * Return a {@link Page} of {@link EarningRuleDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @param page The page, which should be returned.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public Page<EarningRuleDTO> findByCriteria(EarningRuleCriteria criteria, Pageable page) {
        LOG.debug("find by criteria : {}, page: {}", criteria, page);
        final Specification<EarningRule> specification = createSpecification(criteria);
        return earningRuleRepository.findAll(specification, page).map(earningRuleMapper::toDto);
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(EarningRuleCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<EarningRule> specification = createSpecification(criteria);
        return earningRuleRepository.count(specification);
    }

    /**
     * Function to convert {@link EarningRuleCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<EarningRule> createSpecification(EarningRuleCriteria criteria) {
        Specification<EarningRule> specification = Specification.unrestricted();
        specification = specification.and((root, query, builder) -> {
            if (Long.class != query.getResultType()) {
                root.fetch(EarningRule_.category, JoinType.LEFT);
            }
            return null;
        });
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = specification.and(
                Specification.allOf(
                    Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : Specification.unrestricted(),
                    buildRangeSpecification(criteria.getId(), EarningRule_.id),
                    buildStringSpecification(criteria.getName(), EarningRule_.name),
                    buildRangeSpecification(criteria.getAmountPerPoint(), EarningRule_.amountPerPoint),
                    buildRangeSpecification(criteria.getTimeFrom(), EarningRule_.timeFrom),
                    buildRangeSpecification(criteria.getTimeTo(), EarningRule_.timeTo),
                    buildRangeSpecification(criteria.getValidFrom(), EarningRule_.validFrom),
                    buildRangeSpecification(criteria.getValidTo(), EarningRule_.validTo),
                    buildSpecification(criteria.getStatus(), EarningRule_.status),
                    buildRangeSpecification(criteria.getVersion(), EarningRule_.version),
                    buildSpecification(criteria.getCategoryId(), root ->
                        root.join(EarningRule_.category, JoinType.LEFT).get(ProductCategory_.id)
                    )
                )
            );
        }
        return specification;
    }
}
