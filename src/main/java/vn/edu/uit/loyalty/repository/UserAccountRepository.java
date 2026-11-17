package vn.edu.uit.loyalty.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;
import vn.edu.uit.loyalty.domain.enumeration.Role;

@Repository
public interface UserAccountRepository extends JpaRepository<UserAccount, Long>, JpaSpecificationExecutor<UserAccount> {
    @EntityGraph(attributePaths = { "store", "member" })
    Optional<UserAccount> findOneByEmailIgnoreCase(String email);

    @Override
    @EntityGraph(attributePaths = { "store" })
    Page<UserAccount> findAll(Specification<UserAccount> spec, Pageable pageable);

    @EntityGraph(attributePaths = { "store" })
    List<UserAccount> findByStoreIdInAndRoleIn(Collection<Long> storeIds, Collection<Role> roles);

    @EntityGraph(attributePaths = { "store" })
    Optional<UserAccount> findWithStoreByIdAndRole(Long id, Role role);

    Page<UserAccount> findByRoleAndStoreId(Role role, Long storeId, Pageable pageable);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByStoreIdAndRoleAndStatus(Long storeId, Role role, AccountStatus status);

    boolean existsByStoreIdAndRoleAndStatusAndIdNot(Long storeId, Role role, AccountStatus status, Long id);

    long countByStoreIdAndRoleAndStatus(Long storeId, Role role, AccountStatus status);
}
