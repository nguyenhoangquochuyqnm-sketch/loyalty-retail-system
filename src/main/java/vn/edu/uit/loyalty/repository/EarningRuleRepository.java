package vn.edu.uit.loyalty.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.EarningRule;
import vn.edu.uit.loyalty.domain.enumeration.RuleStatus;

@Repository
public interface EarningRuleRepository extends JpaRepository<EarningRule, Long>, JpaSpecificationExecutor<EarningRule> {
    @EntityGraph(attributePaths = "category")
    Optional<EarningRule> findOneWithEagerRelationshipsById(Long id);

    @EntityGraph(attributePaths = "category")
    List<EarningRule> findAllWithEagerRelationshipsBy();

    @EntityGraph(attributePaths = "category")
    Page<EarningRule> findAllWithEagerRelationshipsBy(Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Page<EarningRule> findByStatus(RuleStatus status, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    List<EarningRule> findByStatus(RuleStatus status);

    List<EarningRule> findByCategoryIdAndStatus(Long categoryId, RuleStatus status);

    @Query(
        """
        select r from EarningRule r left join fetch r.category
        where r.status = 'ACTIVE' and r.validFrom <= :today and r.validTo >= :today
        """
    )
    List<EarningRule> findActiveRulesByDate(@Param("today") LocalDate today);
}
