package vn.edu.uit.loyalty.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.Wallet;

@Repository
public interface WalletRepository extends JpaRepository<Wallet, Long>, JpaSpecificationExecutor<Wallet> {
    Optional<Wallet> findByMemberId(Long memberId);

    @EntityGraph(attributePaths = "member")
    Optional<Wallet> findOneWithEagerRelationshipsById(Long id);

    @EntityGraph(attributePaths = "member")
    List<Wallet> findAllWithEagerRelationshipsBy();

    @EntityGraph(attributePaths = "member")
    Page<Wallet> findAllWithEagerRelationshipsBy(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM Wallet w WHERE w.member.id = :memberId")
    Optional<Wallet> findForUpdateByMemberId(@Param("memberId") Long memberId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM Wallet w WHERE w.id = :id")
    Optional<Wallet> findForUpdateById(@Param("id") Long id);
}
