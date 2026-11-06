package vn.edu.uit.loyalty.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.Ledger;
import vn.edu.uit.loyalty.service.LedgerService.AvailableEarnLotProjection;

@Repository
public interface LedgerRepository extends JpaRepository<Ledger, Long>, JpaSpecificationExecutor<Ledger> {
    boolean existsByInvoiceId(Long invoiceId);

    Optional<Ledger> findByInvoiceId(Long invoiceId);

    @EntityGraph(attributePaths = { "invoice", "voucher" })
    Optional<Ledger> findOneWithEagerRelationshipsById(Long id);

    @EntityGraph(attributePaths = { "invoice", "voucher" })
    List<Ledger> findAllWithEagerRelationshipsBy();

    // FIFO RULE
    @EntityGraph(attributePaths = { "invoice", "voucher" })
    Page<Ledger> findAllWithEagerRelationshipsBy(Pageable pageable);

    @Query(
        """
        SELECT l.id as earnLedgerId, (l.pointsDelta - COALESCE(SUM(la.points), 0L)) as remainingPoints
        FROM Ledger l
        LEFT JOIN LedgerAllocation la ON la.earnLedger.id = l.id
        WHERE l.wallet.id = :walletId
        AND l.entryType = vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType.EARN
        AND l.expiresAt > :now
        GROUP BY l.id, l.pointsDelta, l.expiresAt
        HAVING (l.pointsDelta - COALESCE(SUM(la.points), 0L)) > 0
        ORDER BY l.expiresAt ASC, l.id ASC
        """
    )
    List<AvailableEarnLotProjection> findAvailableEarnLots(@Param("walletId") Long walletId, @Param("now") Instant now);
}
