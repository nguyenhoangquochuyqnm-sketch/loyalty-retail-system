package vn.edu.uit.loyalty.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.UserAccount;

/**
 * Spring Data JPA repository for the UserAccount entity.
 */
@Repository
public interface UserAccountRepository extends JpaRepository<UserAccount, Long>, JpaSpecificationExecutor<UserAccount> {
    @EntityGraph(attributePaths = { "store", "member" })
    Optional<UserAccount> findOneByEmailIgnoreCase(String email);

    default Optional<UserAccount> findOneWithEagerRelationships(Long id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<UserAccount> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<UserAccount> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select userAccount from UserAccount userAccount left join fetch userAccount.store",
        countQuery = "select count(userAccount) from UserAccount userAccount"
    )
    Page<UserAccount> findAllWithToOneRelationships(Pageable pageable);

    @Query("select userAccount from UserAccount userAccount left join fetch userAccount.store")
    List<UserAccount> findAllWithToOneRelationships();

    @Query("select userAccount from UserAccount userAccount left join fetch userAccount.store where userAccount.id =:id")
    Optional<UserAccount> findOneWithToOneRelationships(@Param("id") Long id);
}
