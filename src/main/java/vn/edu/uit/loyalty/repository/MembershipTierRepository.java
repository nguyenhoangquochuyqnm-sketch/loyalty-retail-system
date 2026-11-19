package vn.edu.uit.loyalty.repository;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.MembershipTier;

@Repository
public interface MembershipTierRepository extends JpaRepository<MembershipTier, Long>, JpaSpecificationExecutor<MembershipTier> {
    Optional<MembershipTier> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    Optional<MembershipTier> findFirstByOrderByRankOrderAsc();

    List<MembershipTier> findAllByOrderByRankOrderAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from MembershipTier t order by t.rankOrder asc")
    List<MembershipTier> findAllForUpdateOrderByRankOrderAsc();

    @Query(
        """
        select t from MembershipTier t
        where t.isActive = true
          and t.threshold <= :spending
        order by t.rankOrder desc
        limit 1
        """
    )
    Optional<MembershipTier> findMostQualifiedTier(@Param("spending") BigDecimal spending);

    @Query(
        """
        select t from MembershipTier t
        where t.isActive = true
          and t.rankOrder > :currentRankOrder
        order by t.rankOrder asc
        limit 1
        """
    )
    Optional<MembershipTier> findNextActiveTier(@Param("currentRankOrder") Integer currentRankOrder);
}
