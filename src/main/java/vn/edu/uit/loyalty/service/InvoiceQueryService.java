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
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.repository.InvoiceRepository;
import vn.edu.uit.loyalty.service.criteria.InvoiceCriteria;
import vn.edu.uit.loyalty.service.dto.InvoiceDTO;
import vn.edu.uit.loyalty.service.mapper.InvoiceMapper;

/**
 * Service for executing complex queries for {@link Invoice} entities in the database.
 * The main input is a {@link InvoiceCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link Page} of {@link InvoiceDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class InvoiceQueryService extends QueryService<Invoice> {

    private static final Logger LOG = LoggerFactory.getLogger(InvoiceQueryService.class);

    private final InvoiceRepository invoiceRepository;

    private final InvoiceMapper invoiceMapper;

    public InvoiceQueryService(InvoiceRepository invoiceRepository, InvoiceMapper invoiceMapper) {
        this.invoiceRepository = invoiceRepository;
        this.invoiceMapper = invoiceMapper;
    }

    /**
     * Return a {@link Page} of {@link InvoiceDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @param page The page, which should be returned.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public Page<InvoiceDTO> findByCriteria(InvoiceCriteria criteria, Pageable page) {
        LOG.debug("find by criteria : {}, page: {}", criteria, page);
        final Specification<Invoice> specification = createSpecification(criteria);
        return invoiceRepository.findAll(specification, page).map(invoiceMapper::toDto);
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(InvoiceCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<Invoice> specification = createSpecification(criteria);
        return invoiceRepository.count(specification);
    }

    /**
     * Function to convert {@link InvoiceCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<Invoice> createSpecification(InvoiceCriteria criteria) {
        Specification<Invoice> specification = Specification.unrestricted();
        specification = specification.and((root, query, builder) -> {
            if (Long.class != query.getResultType()) {
                root.fetch(Invoice_.member, JoinType.LEFT);
                root.fetch(Invoice_.store, JoinType.LEFT);
                root.fetch(Invoice_.cashier, JoinType.LEFT);
            }
            return null;
        });
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = specification.and(
                Specification.allOf(
                    Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : Specification.unrestricted(),
                    buildRangeSpecification(criteria.getId(), Invoice_.id),
                    buildStringSpecification(criteria.getInvoiceNo(), Invoice_.invoiceNo),
                    buildSpecification(criteria.getStatus(), Invoice_.status),
                    buildRangeSpecification(criteria.getGrossTotal(), Invoice_.grossTotal),
                    buildRangeSpecification(criteria.getDiscountAmount(), Invoice_.discountAmount),
                    buildRangeSpecification(criteria.getTotal(), Invoice_.total),
                    buildRangeSpecification(criteria.getMultiplierSnapshot(), Invoice_.multiplierSnapshot),
                    buildRangeSpecification(criteria.getCreatedAt(), Invoice_.createdAt),
                    buildRangeSpecification(criteria.getPaidAt(), Invoice_.paidAt),
                    buildSpecification(criteria.getMemberId(), root -> root.join(Invoice_.member, JoinType.LEFT).get(Member_.id)),
                    buildSpecification(criteria.getStoreId(), root -> root.join(Invoice_.store, JoinType.LEFT).get(Store_.id)),
                    buildSpecification(criteria.getCashierId(), root -> root.join(Invoice_.cashier, JoinType.LEFT).get(UserAccount_.id))
                )
            );
        }
        return specification;
    }
}
