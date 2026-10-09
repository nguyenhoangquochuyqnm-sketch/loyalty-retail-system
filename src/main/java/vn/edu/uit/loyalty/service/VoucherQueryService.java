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
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.repository.VoucherRepository;
import vn.edu.uit.loyalty.service.criteria.VoucherCriteria;
import vn.edu.uit.loyalty.service.dto.VoucherDTO;
import vn.edu.uit.loyalty.service.mapper.VoucherMapper;

/**
 * Service for executing complex queries for {@link Voucher} entities in the database.
 * The main input is a {@link VoucherCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link Page} of {@link VoucherDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class VoucherQueryService extends QueryService<Voucher> {

    private static final Logger LOG = LoggerFactory.getLogger(VoucherQueryService.class);

    private final VoucherRepository voucherRepository;

    private final VoucherMapper voucherMapper;

    public VoucherQueryService(VoucherRepository voucherRepository, VoucherMapper voucherMapper) {
        this.voucherRepository = voucherRepository;
        this.voucherMapper = voucherMapper;
    }

    /**
     * Return a {@link Page} of {@link VoucherDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @param page The page, which should be returned.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public Page<VoucherDTO> findByCriteria(VoucherCriteria criteria, Pageable page) {
        LOG.debug("find by criteria : {}, page: {}", criteria, page);
        final Specification<Voucher> specification = createSpecification(criteria);
        return voucherRepository.findAll(specification, page).map(voucherMapper::toDto);
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(VoucherCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<Voucher> specification = createSpecification(criteria);
        return voucherRepository.count(specification);
    }

    /**
     * Function to convert {@link VoucherCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<Voucher> createSpecification(VoucherCriteria criteria) {
        Specification<Voucher> specification = Specification.unrestricted();
        specification = specification.and((root, query, builder) -> {
            if (Long.class != query.getResultType()) {
                root.fetch(Voucher_.reward, JoinType.LEFT);
                root.fetch(Voucher_.member, JoinType.LEFT);
                root.fetch(Voucher_.invoice, JoinType.LEFT);
                root.fetch(Voucher_.cancelledBy, JoinType.LEFT);
            }
            return null;
        });
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = specification.and(
                Specification.allOf(
                    Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : Specification.unrestricted(),
                    buildRangeSpecification(criteria.getId(), Voucher_.id),
                    buildSpecification(criteria.getCode(), Voucher_.code),
                    buildSpecification(criteria.getDiscountType(), Voucher_.discountType),
                    buildRangeSpecification(criteria.getDiscountValue(), Voucher_.discountValue),
                    buildRangeSpecification(criteria.getMinInvoiceAmount(), Voucher_.minInvoiceAmount),
                    buildSpecification(criteria.getStatus(), Voucher_.status),
                    buildRangeSpecification(criteria.getIssuedAt(), Voucher_.issuedAt),
                    buildRangeSpecification(criteria.getExpiryDate(), Voucher_.expiryDate),
                    buildStringSpecification(criteria.getIdempotencyKey(), Voucher_.idempotencyKey),
                    buildRangeSpecification(criteria.getLockedAt(), Voucher_.lockedAt),
                    buildRangeSpecification(criteria.getLockExpiresAt(), Voucher_.lockExpiresAt),
                    buildRangeSpecification(criteria.getUsedAt(), Voucher_.usedAt),
                    buildSpecification(criteria.getRewardId(), root -> root.join(Voucher_.reward, JoinType.LEFT).get(Reward_.id)),
                    buildSpecification(criteria.getMemberId(), root -> root.join(Voucher_.member, JoinType.LEFT).get(Member_.id)),
                    buildSpecification(criteria.getInvoiceId(), root -> root.join(Voucher_.invoice, JoinType.LEFT).get(Invoice_.id)),
                    buildSpecification(criteria.getCancelledById(), root ->
                        root.join(Voucher_.cancelledBy, JoinType.LEFT).get(UserAccount_.id)
                    )
                )
            );
        }
        return specification;
    }
}
