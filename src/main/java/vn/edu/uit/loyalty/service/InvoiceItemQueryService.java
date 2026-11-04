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
import vn.edu.uit.loyalty.domain.InvoiceItem;
import vn.edu.uit.loyalty.repository.InvoiceItemRepository;
import vn.edu.uit.loyalty.service.criteria.InvoiceItemCriteria;
import vn.edu.uit.loyalty.service.dto.InvoiceItemDTO;
import vn.edu.uit.loyalty.service.mapper.InvoiceItemMapper;

/**
 * Service for executing complex queries for {@link InvoiceItem} entities in the database.
 * The main input is a {@link InvoiceItemCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link List} of {@link InvoiceItemDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class InvoiceItemQueryService extends QueryService<InvoiceItem> {

    private static final Logger LOG = LoggerFactory.getLogger(InvoiceItemQueryService.class);

    private final InvoiceItemRepository invoiceItemRepository;

    private final InvoiceItemMapper invoiceItemMapper;

    public InvoiceItemQueryService(InvoiceItemRepository invoiceItemRepository, InvoiceItemMapper invoiceItemMapper) {
        this.invoiceItemRepository = invoiceItemRepository;
        this.invoiceItemMapper = invoiceItemMapper;
    }

    /**
     * Return a {@link List} of {@link InvoiceItemDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public List<InvoiceItemDTO> findByCriteria(InvoiceItemCriteria criteria) {
        LOG.debug("find by criteria : {}", criteria);
        final Specification<InvoiceItem> specification = createSpecification(criteria);
        return invoiceItemMapper.toDto(invoiceItemRepository.findAll(specification));
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(InvoiceItemCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<InvoiceItem> specification = createSpecification(criteria);
        return invoiceItemRepository.count(specification);
    }

    /**
     * Function to convert {@link InvoiceItemCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<InvoiceItem> createSpecification(InvoiceItemCriteria criteria) {
        Specification<InvoiceItem> specification = Specification.unrestricted();
        specification = specification.and((root, query, builder) -> {
            if (Long.class != query.getResultType()) {
                root.fetch(InvoiceItem_.invoice, JoinType.LEFT);
                root.fetch(InvoiceItem_.product, JoinType.LEFT);
            }
            return null;
        });
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = specification.and(
                Specification.allOf(
                    Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : Specification.unrestricted(),
                    buildRangeSpecification(criteria.getId(), InvoiceItem_.id),
                    buildStringSpecification(criteria.getProductName(), InvoiceItem_.productName),
                    buildStringSpecification(criteria.getCategoryName(), InvoiceItem_.categoryName),
                    buildRangeSpecification(criteria.getCategoryId(), InvoiceItem_.categoryId),
                    buildRangeSpecification(criteria.getUnitPrice(), InvoiceItem_.unitPrice),
                    buildRangeSpecification(criteria.getQuantity(), InvoiceItem_.quantity),
                    buildRangeSpecification(criteria.getLineTotal(), InvoiceItem_.lineTotal),
                    buildSpecification(criteria.getInvoiceId(), root -> root.join(InvoiceItem_.invoice, JoinType.LEFT).get(Invoice_.id)),
                    buildSpecification(criteria.getProductId(), root -> root.join(InvoiceItem_.product, JoinType.LEFT).get(Product_.id))
                )
            );
        }
        return specification;
    }
}
