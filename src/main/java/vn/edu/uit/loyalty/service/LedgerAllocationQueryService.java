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
import vn.edu.uit.loyalty.domain.LedgerAllocation;
import vn.edu.uit.loyalty.repository.LedgerAllocationRepository;
import vn.edu.uit.loyalty.service.criteria.LedgerAllocationCriteria;
import vn.edu.uit.loyalty.service.dto.LedgerAllocationDTO;
import vn.edu.uit.loyalty.service.mapper.LedgerAllocationMapper;

/**
 * Service for executing complex queries for {@link LedgerAllocation} entities in the database.
 * The main input is a {@link LedgerAllocationCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link List} of {@link LedgerAllocationDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class LedgerAllocationQueryService extends QueryService<LedgerAllocation> {

    private static final Logger LOG = LoggerFactory.getLogger(LedgerAllocationQueryService.class);

    private final LedgerAllocationRepository ledgerAllocationRepository;

    private final LedgerAllocationMapper ledgerAllocationMapper;

    public LedgerAllocationQueryService(
        LedgerAllocationRepository ledgerAllocationRepository,
        LedgerAllocationMapper ledgerAllocationMapper
    ) {
        this.ledgerAllocationRepository = ledgerAllocationRepository;
        this.ledgerAllocationMapper = ledgerAllocationMapper;
    }

    /**
     * Return a {@link List} of {@link LedgerAllocationDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public List<LedgerAllocationDTO> findByCriteria(LedgerAllocationCriteria criteria) {
        LOG.debug("find by criteria : {}", criteria);
        final Specification<LedgerAllocation> specification = createSpecification(criteria);
        return ledgerAllocationMapper.toDto(ledgerAllocationRepository.findAll(specification));
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(LedgerAllocationCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<LedgerAllocation> specification = createSpecification(criteria);
        return ledgerAllocationRepository.count(specification);
    }

    /**
     * Function to convert {@link LedgerAllocationCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<LedgerAllocation> createSpecification(LedgerAllocationCriteria criteria) {
        Specification<LedgerAllocation> specification = Specification.unrestricted();
        specification = specification.and((root, query, builder) -> {
            if (Long.class != query.getResultType()) {
                root.fetch(LedgerAllocation_.spendLedger, JoinType.LEFT);
                root.fetch(LedgerAllocation_.earnLedger, JoinType.LEFT);
            }
            return null;
        });
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = specification.and(
                Specification.allOf(
                    Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : Specification.unrestricted(),
                    buildRangeSpecification(criteria.getId(), LedgerAllocation_.id),
                    buildRangeSpecification(criteria.getPoints(), LedgerAllocation_.points),
                    buildSpecification(criteria.getSpendLedgerId(), root ->
                        root.join(LedgerAllocation_.spendLedger, JoinType.LEFT).get(Ledger_.id)
                    ),
                    buildSpecification(criteria.getEarnLedgerId(), root ->
                        root.join(LedgerAllocation_.earnLedger, JoinType.LEFT).get(Ledger_.id)
                    )
                )
            );
        }
        return specification;
    }
}
