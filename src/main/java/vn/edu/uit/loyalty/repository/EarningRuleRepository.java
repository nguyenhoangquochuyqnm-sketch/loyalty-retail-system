package vn.edu.uit.loyalty.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.EarningRule;

/**
 * Spring Data JPA repository for the EarningRule entity.
 */
@Repository
public interface EarningRuleRepository extends JpaRepository<EarningRule, Long>, JpaSpecificationExecutor<EarningRule> {
    default Optional<EarningRule> findOneWithEagerRelationships(Long id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<EarningRule> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<EarningRule> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select earningRule from EarningRule earningRule left join fetch earningRule.category",
        countQuery = "select count(earningRule) from EarningRule earningRule"
    )
    Page<EarningRule> findAllWithToOneRelationships(Pageable pageable);

    @Query("select earningRule from EarningRule earningRule left join fetch earningRule.category")
    List<EarningRule> findAllWithToOneRelationships();

    @Query("select earningRule from EarningRule earningRule left join fetch earningRule.category where earningRule.id =:id")
    Optional<EarningRule> findOneWithToOneRelationships(@Param("id") Long id);
}
