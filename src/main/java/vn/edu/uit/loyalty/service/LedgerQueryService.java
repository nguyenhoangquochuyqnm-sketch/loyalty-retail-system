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
import vn.edu.uit.loyalty.domain.Ledger;
import vn.edu.uit.loyalty.repository.LedgerRepository;
import vn.edu.uit.loyalty.service.criteria.LedgerCriteria;
import vn.edu.uit.loyalty.service.dto.LedgerDTO;
import vn.edu.uit.loyalty.service.mapper.LedgerMapper;

/**
 * Service for executing complex queries for {@link Ledger} entities in the database.
 * The main input is a {@link LedgerCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link Page} of {@link LedgerDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class LedgerQueryService extends QueryService<Ledger> {

    private static final Logger LOG = LoggerFactory.getLogger(LedgerQueryService.class);

    private final LedgerRepository ledgerRepository;

    private final LedgerMapper ledgerMapper;

    public LedgerQueryService(LedgerRepository ledgerRepository, LedgerMapper ledgerMapper) {
        this.ledgerRepository = ledgerRepository;
        this.ledgerMapper = ledgerMapper;
    }

    /**
     * Return a {@link Page} of {@link LedgerDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @param page The page, which should be returned.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public Page<LedgerDTO> findByCriteria(LedgerCriteria criteria, Pageable page) {
        LOG.debug("find by criteria : {}, page: {}", criteria, page);
        final Specification<Ledger> specification = createSpecification(criteria);
        return ledgerRepository.findAll(specification, page).map(ledgerMapper::toDto);
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(LedgerCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<Ledger> specification = createSpecification(criteria);
        return ledgerRepository.count(specification);
    }

    /**
     * Function to convert {@link LedgerCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<Ledger> createSpecification(LedgerCriteria criteria) {
        Specification<Ledger> specification = Specification.unrestricted();
        specification = specification.and((root, query, builder) -> {
            if (Long.class != query.getResultType()) {
                root.fetch(Ledger_.wallet, JoinType.LEFT);
                root.fetch(Ledger_.invoice, JoinType.LEFT);
                root.fetch(Ledger_.voucher, JoinType.LEFT);
                root.fetch(Ledger_.referenceLedger, JoinType.LEFT);
            }
            return null;
        });
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = specification.and(
                Specification.allOf(
                    Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : Specification.unrestricted(),
                    buildRangeSpecification(criteria.getId(), Ledger_.id),
                    buildSpecification(criteria.getEntryType(), Ledger_.entryType),
                    buildRangeSpecification(criteria.getPointsDelta(), Ledger_.pointsDelta),
                    buildRangeSpecification(criteria.getExpiresAt(), Ledger_.expiresAt),
                    buildRangeSpecification(criteria.getCreatedAt(), Ledger_.createdAt),
                    buildSpecification(criteria.getWalletId(), root -> root.join(Ledger_.wallet, JoinType.LEFT).get(Wallet_.id)),
                    buildSpecification(criteria.getInvoiceId(), root -> root.join(Ledger_.invoice, JoinType.LEFT).get(Invoice_.id)),
                    buildSpecification(criteria.getVoucherId(), root -> root.join(Ledger_.voucher, JoinType.LEFT).get(Voucher_.id)),
                    buildSpecification(criteria.getReferenceLedgerId(), root ->
                        root.join(Ledger_.referenceLedger, JoinType.LEFT).get(Ledger_.id)
                    )
                )
            );
        }
        return specification;
    }
}
