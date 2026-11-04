package vn.edu.uit.loyalty.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.jhipster.service.QueryService;
import vn.edu.uit.loyalty.domain.*; // for static metamodels
import vn.edu.uit.loyalty.domain.Reward;
import vn.edu.uit.loyalty.repository.RewardRepository;
import vn.edu.uit.loyalty.service.criteria.RewardCriteria;
import vn.edu.uit.loyalty.service.dto.RewardDTO;
import vn.edu.uit.loyalty.service.mapper.RewardMapper;

/**
 * Service for executing complex queries for {@link Reward} entities in the database.
 * The main input is a {@link RewardCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link Page} of {@link RewardDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class RewardQueryService extends QueryService<Reward> {

    private static final Logger LOG = LoggerFactory.getLogger(RewardQueryService.class);

    private final RewardRepository rewardRepository;

    private final RewardMapper rewardMapper;

    public RewardQueryService(RewardRepository rewardRepository, RewardMapper rewardMapper) {
        this.rewardRepository = rewardRepository;
        this.rewardMapper = rewardMapper;
    }

    /**
     * Return a {@link Page} of {@link RewardDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @param page The page, which should be returned.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public Page<RewardDTO> findByCriteria(RewardCriteria criteria, Pageable page) {
        LOG.debug("find by criteria : {}, page: {}", criteria, page);
        final Specification<Reward> specification = createSpecification(criteria);
        return rewardRepository.findAll(specification, page).map(rewardMapper::toDto);
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(RewardCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<Reward> specification = createSpecification(criteria);
        return rewardRepository.count(specification);
    }

    /**
     * Function to convert {@link RewardCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<Reward> createSpecification(RewardCriteria criteria) {
        Specification<Reward> specification = Specification.unrestricted();
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = specification.and(
                Specification.allOf(
                    Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : Specification.unrestricted(),
                    buildRangeSpecification(criteria.getId(), Reward_.id),
                    buildStringSpecification(criteria.getName(), Reward_.name),
                    buildStringSpecification(criteria.getDescription(), Reward_.description),
                    buildSpecification(criteria.getDiscountType(), Reward_.discountType),
                    buildRangeSpecification(criteria.getDiscountValue(), Reward_.discountValue),
                    buildRangeSpecification(criteria.getMinInvoiceAmount(), Reward_.minInvoiceAmount),
                    buildRangeSpecification(criteria.getPointsRequired(), Reward_.pointsRequired),
                    buildRangeSpecification(criteria.getStockQuantity(), Reward_.stockQuantity),
                    buildRangeSpecification(criteria.getValidityDays(), Reward_.validityDays),
                    buildSpecification(criteria.getStatus(), Reward_.status),
                    buildRangeSpecification(criteria.getVersion(), Reward_.version)
                )
            );
        }
        return specification;
    }
}
