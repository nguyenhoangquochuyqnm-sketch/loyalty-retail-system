package vn.edu.uit.loyalty.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.EarningRule;

@Repository
public interface EarningRuleRepository extends JpaRepository<EarningRule, Long>, JpaSpecificationExecutor<EarningRule> {
    @EntityGraph(attributePaths = "category")
    Optional<EarningRule> findOneWithEagerRelationshipsById(Long id);

    @EntityGraph(attributePaths = "category")
    List<EarningRule> findAllWithEagerRelationshipsBy();

    @EntityGraph(attributePaths = "category")
    Page<EarningRule> findAllWithEagerRelationshipsBy(Pageable pageable);
}
