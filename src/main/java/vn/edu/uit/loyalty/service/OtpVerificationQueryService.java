package vn.edu.uit.loyalty.service;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.jhipster.service.QueryService;
import vn.edu.uit.loyalty.domain.*; // for static metamodels
import vn.edu.uit.loyalty.domain.OtpVerification;
import vn.edu.uit.loyalty.repository.OtpVerificationRepository;
import vn.edu.uit.loyalty.service.criteria.OtpVerificationCriteria;
import vn.edu.uit.loyalty.service.dto.OtpVerificationDTO;
import vn.edu.uit.loyalty.service.mapper.OtpVerificationMapper;

/**
 * Service for executing complex queries for {@link OtpVerification} entities in the database.
 * The main input is a {@link OtpVerificationCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link List} of {@link OtpVerificationDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class OtpVerificationQueryService extends QueryService<OtpVerification> {

    private static final Logger LOG = LoggerFactory.getLogger(OtpVerificationQueryService.class);

    private final OtpVerificationRepository otpVerificationRepository;

    private final OtpVerificationMapper otpVerificationMapper;

    public OtpVerificationQueryService(OtpVerificationRepository otpVerificationRepository, OtpVerificationMapper otpVerificationMapper) {
        this.otpVerificationRepository = otpVerificationRepository;
        this.otpVerificationMapper = otpVerificationMapper;
    }

    /**
     * Return a {@link List} of {@link OtpVerificationDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public List<OtpVerificationDTO> findByCriteria(OtpVerificationCriteria criteria) {
        LOG.debug("find by criteria : {}", criteria);
        final Specification<OtpVerification> specification = createSpecification(criteria);
        return otpVerificationMapper.toDto(otpVerificationRepository.findAll(specification));
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(OtpVerificationCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<OtpVerification> specification = createSpecification(criteria);
        return otpVerificationRepository.count(specification);
    }

    /**
     * Function to convert {@link OtpVerificationCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<OtpVerification> createSpecification(OtpVerificationCriteria criteria) {
        Specification<OtpVerification> specification = Specification.unrestricted();
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = specification.and(
                Specification.allOf(
                    Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : Specification.unrestricted(),
                    buildRangeSpecification(criteria.getId(), OtpVerification_.id),
                    buildStringSpecification(criteria.getEmail(), OtpVerification_.email),
                    buildStringSpecification(criteria.getName(), OtpVerification_.name),
                    buildStringSpecification(criteria.getPasswordHash(), OtpVerification_.passwordHash),
                    buildStringSpecification(criteria.getOtpHash(), OtpVerification_.otpHash),
                    buildRangeSpecification(criteria.getAttempts(), OtpVerification_.attempts),
                    buildRangeSpecification(criteria.getExpiresAt(), OtpVerification_.expiresAt),
                    buildRangeSpecification(criteria.getConsumedAt(), OtpVerification_.consumedAt)
                )
            );
        }
        return specification;
    }
}
