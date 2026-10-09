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
import vn.edu.uit.loyalty.domain.InvoiceRuleHit;
import vn.edu.uit.loyalty.repository.InvoiceRuleHitRepository;
import vn.edu.uit.loyalty.service.criteria.InvoiceRuleHitCriteria;
import vn.edu.uit.loyalty.service.dto.InvoiceRuleHitDTO;
import vn.edu.uit.loyalty.service.mapper.InvoiceRuleHitMapper;

/**
 * Service for executing complex queries for {@link InvoiceRuleHit} entities in the database.
 * The main input is a {@link InvoiceRuleHitCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link List} of {@link InvoiceRuleHitDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class InvoiceRuleHitQueryService extends QueryService<InvoiceRuleHit> {

    private static final Logger LOG = LoggerFactory.getLogger(InvoiceRuleHitQueryService.class);

    private final InvoiceRuleHitRepository invoiceRuleHitRepository;

    private final InvoiceRuleHitMapper invoiceRuleHitMapper;

    public InvoiceRuleHitQueryService(InvoiceRuleHitRepository invoiceRuleHitRepository, InvoiceRuleHitMapper invoiceRuleHitMapper) {
        this.invoiceRuleHitRepository = invoiceRuleHitRepository;
        this.invoiceRuleHitMapper = invoiceRuleHitMapper;
    }

    /**
     * Return a {@link List} of {@link InvoiceRuleHitDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public List<InvoiceRuleHitDTO> findByCriteria(InvoiceRuleHitCriteria criteria) {
        LOG.debug("find by criteria : {}", criteria);
        final Specification<InvoiceRuleHit> specification = createSpecification(criteria);
        return invoiceRuleHitMapper.toDto(invoiceRuleHitRepository.findAll(specification));
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(InvoiceRuleHitCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<InvoiceRuleHit> specification = createSpecification(criteria);
        return invoiceRuleHitRepository.count(specification);
    }

    /**
     * Function to convert {@link InvoiceRuleHitCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<InvoiceRuleHit> createSpecification(InvoiceRuleHitCriteria criteria) {
        Specification<InvoiceRuleHit> specification = Specification.unrestricted();
        specification = specification.and((root, query, builder) -> {
            if (Long.class != query.getResultType()) {
                root.fetch(InvoiceRuleHit_.invoice, JoinType.LEFT);
                root.fetch(InvoiceRuleHit_.rule, JoinType.LEFT);
            }
            return null;
        });
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = specification.and(
                Specification.allOf(
                    Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : Specification.unrestricted(),
                    buildRangeSpecification(criteria.getId(), InvoiceRuleHit_.id),
                    buildRangeSpecification(criteria.getMatchedAmount(), InvoiceRuleHit_.matchedAmount),
                    buildRangeSpecification(criteria.getRawPoints(), InvoiceRuleHit_.rawPoints),
                    buildSpecification(criteria.getInvoiceId(), root -> root.join(InvoiceRuleHit_.invoice, JoinType.LEFT).get(Invoice_.id)),
                    buildSpecification(criteria.getRuleId(), root -> root.join(InvoiceRuleHit_.rule, JoinType.LEFT).get(EarningRule_.id))
                )
            );
        }
        return specification;
    }
}
