package vn.edu.uit.loyalty.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.TierHistory;

/**
 * Spring Data JPA repository for the TierHistory entity.
 */
@Repository
public interface TierHistoryRepository extends JpaRepository<TierHistory, Long>, JpaSpecificationExecutor<TierHistory> {
    default Optional<TierHistory> findOneWithEagerRelationships(Long id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<TierHistory> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<TierHistory> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select tierHistory from TierHistory tierHistory left join fetch tierHistory.member left join fetch tierHistory.fromTier left join fetch tierHistory.toTier",
        countQuery = "select count(tierHistory) from TierHistory tierHistory"
    )
    Page<TierHistory> findAllWithToOneRelationships(Pageable pageable);

    @Query(
        "select tierHistory from TierHistory tierHistory left join fetch tierHistory.member left join fetch tierHistory.fromTier left join fetch tierHistory.toTier"
    )
    List<TierHistory> findAllWithToOneRelationships();

    @Query(
        "select tierHistory from TierHistory tierHistory left join fetch tierHistory.member left join fetch tierHistory.fromTier left join fetch tierHistory.toTier where tierHistory.id =:id"
    )
    Optional<TierHistory> findOneWithToOneRelationships(@Param("id") Long id);

    boolean existsByFromTierIdOrToTierId(Long fromTierId, Long toTierId);

    @Query(
        """
        select count(distinct th.member.id)
        from TierHistory th
        where th.reason = vn.edu.uit.loyalty.domain.enumeration.TierChangeReason.UPGRADE
          and th.changedAt >= :start
          and th.changedAt < :end
        """
    )
    long countDistinctUpgradedMembersBetween(@Param("start") Instant start, @Param("end") Instant end);
}
