package vn.edu.uit.loyalty.repository;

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
}
