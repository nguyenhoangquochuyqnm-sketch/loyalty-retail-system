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
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.service.criteria.UserAccountCriteria;
import vn.edu.uit.loyalty.service.dto.UserAccountDTO;
import vn.edu.uit.loyalty.service.mapper.UserAccountMapper;

/**
 * Service for executing complex queries for {@link UserAccount} entities in the database.
 * The main input is a {@link UserAccountCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link List} of {@link UserAccountDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class UserAccountQueryService extends QueryService<UserAccount> {

    private static final Logger LOG = LoggerFactory.getLogger(UserAccountQueryService.class);

    private final UserAccountRepository userAccountRepository;

    private final UserAccountMapper userAccountMapper;

    public UserAccountQueryService(UserAccountRepository userAccountRepository, UserAccountMapper userAccountMapper) {
        this.userAccountRepository = userAccountRepository;
        this.userAccountMapper = userAccountMapper;
    }

    /**
     * Return a {@link List} of {@link UserAccountDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public List<UserAccountDTO> findByCriteria(UserAccountCriteria criteria) {
        LOG.debug("find by criteria : {}", criteria);
        final Specification<UserAccount> specification = createSpecification(criteria);
        return userAccountMapper.toDto(userAccountRepository.findAll(specification));
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(UserAccountCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<UserAccount> specification = createSpecification(criteria);
        return userAccountRepository.count(specification);
    }

    /**
     * Function to convert {@link UserAccountCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<UserAccount> createSpecification(UserAccountCriteria criteria) {
        Specification<UserAccount> specification = Specification.unrestricted();
        specification = specification.and((root, query, builder) -> {
            if (Long.class != query.getResultType()) {
                root.fetch(UserAccount_.store, JoinType.LEFT);
            }
            return null;
        });
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = specification.and(
                Specification.allOf(
                    Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : Specification.unrestricted(),
                    buildRangeSpecification(criteria.getId(), UserAccount_.id),
                    buildStringSpecification(criteria.getEmail(), UserAccount_.email),
                    buildStringSpecification(criteria.getPasswordHash(), UserAccount_.passwordHash),
                    buildStringSpecification(criteria.getName(), UserAccount_.name),
                    buildSpecification(criteria.getRole(), UserAccount_.role),
                    buildSpecification(criteria.getStatus(), UserAccount_.status),
                    buildSpecification(criteria.getEmailVerified(), UserAccount_.emailVerified),
                    buildRangeSpecification(criteria.getCreatedAt(), UserAccount_.createdAt),
                    buildSpecification(criteria.getStoreId(), root -> root.join(UserAccount_.store, JoinType.LEFT).get(Store_.id)),
                    buildSpecification(criteria.getMemberId(), root -> root.join(UserAccount_.member, JoinType.LEFT).get(Member_.id))
                )
            );
        }
        return specification;
    }
}
