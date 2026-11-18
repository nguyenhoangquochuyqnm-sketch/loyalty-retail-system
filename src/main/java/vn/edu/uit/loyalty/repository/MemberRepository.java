package vn.edu.uit.loyalty.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.Member;

@Repository
public interface MemberRepository extends JpaRepository<Member, Long>, JpaSpecificationExecutor<Member> {
    @Query(
        "select m from Member m left join fetch m.user left join fetch m.tier left join fetch m.wallet where m.qrCode = :identifier or lower(m.user.email) = lower(:identifier)"
    )
    Optional<Member> findByQrCodeWithUserAndTier(@Param("identifier") String identifier);

    @EntityGraph(attributePaths = { "user", "tier" })
    Optional<Member> findWithRelationshipsById(Long id);

    @EntityGraph(attributePaths = { "user", "tier" })
    List<Member> findAllWithRelationshipsBy();

    @EntityGraph(attributePaths = { "user", "tier" })
    Page<Member> findAllWithRelationshipsBy(Pageable pageable);

    @Override
    @EntityGraph(attributePaths = { "user", "tier" })
    Page<Member> findAll(Specification<Member> spec, Pageable pageable);

    long countByTierId(Long tierId);

    boolean existsByTierId(Long tierId);

    // TIER EVALUATION JOB: LOCK MEMBER ROW SO A CONCURRENT INVOICE UPGRADE CANNOT INTERLEAVE
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Member m where m.id = :id")
    Optional<Member> findForUpdateById(@Param("id") Long id);

    // TIER EVALUATION JOB: KEYSET PAGINATION (id > :afterId) SO FAILED MEMBERS DON'T BLOCK NEXT BATCH
    @Query("select m.id from Member m where m.id > :afterId order by m.id asc")
    List<Long> findIdsAfterId(@Param("afterId") Long afterId, Pageable pageable);

    public interface TierMemberCountProjection {
        Long getTierId();

        String getTierName();

        Integer getRankOrder();

        Long getMemberCount();
    }

    @Query(
        """
        select t.id as tierId, t.name as tierName, t.rankOrder as rankOrder, count(m.id) as memberCount
        from MembershipTier t
        left join Member m on m.tier.id = t.id
        where t.isActive = true or m.id is not null
        group by t.id, t.name, t.rankOrder
        order by t.rankOrder asc
        """
    )
    List<TierMemberCountProjection> countMembersGroupedByTier();
}
