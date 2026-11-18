package vn.edu.uit.loyalty.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.Ledger;
import vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType;
import vn.edu.uit.loyalty.service.LedgerService.AvailableEarnLotProjection;

@Repository
public interface LedgerRepository extends JpaRepository<Ledger, Long>, JpaSpecificationExecutor<Ledger> {
    boolean existsByInvoiceId(Long invoiceId);

    Optional<Ledger> findByInvoiceId(Long invoiceId);

    @Query("SELECT l FROM Ledger l WHERE l.invoice.id IN :invoiceIds AND l.entryType = :entryType")
    List<Ledger> findAllByInvoiceIdInAndEntryType(
        @Param("invoiceIds") Collection<Long> invoiceIds,
        @Param("entryType") LedgerEntryType entryType
    );

    @EntityGraph(attributePaths = { "invoice", "voucher" })
    Page<Ledger> findAll(Specification<Ledger> spec, Pageable pageable);

    // Spring Data interface-based projection
    public interface WalletBalanceTotalsProjection {
        Long getTotalEarned();

        Long getTotalRedeemed();

        Long getTotalExpired();
    }

    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN l.entryType = vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType.EARN THEN l.pointsDelta ELSE 0 END), 0L) AS totalEarned,
            COALESCE(SUM(CASE WHEN l.entryType = vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType.REDEEM THEN ABS(l.pointsDelta) ELSE 0 END), 0L) AS totalRedeemed,
            COALESCE(SUM(CASE WHEN l.entryType = vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType.EXPIRE THEN ABS(l.pointsDelta) ELSE 0 END), 0L) AS totalExpired
        FROM Ledger l
        WHERE l.wallet.id = :walletId
        """
    )
    WalletBalanceTotalsProjection sumPointsBreakdownByWalletId(@Param("walletId") Long walletId);

    // FIFO RULE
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

    // EXPIRY JOB: EARN LOTS PAST expiresAt THAT STILL HAVE UNSPENT POINTS AND HAVE
    // NOT BEEN EXPIRED YET
    // KEYSET PAGINATION (id > :afterId) SO FAILED LOTS DON'T BLOCK NEXT BATCH
    @Query(
        """
        SELECT l.id
        FROM Ledger l
        LEFT JOIN LedgerAllocation la ON la.earnLedger.id = l.id
        WHERE l.entryType = vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType.EARN
        AND l.expiresAt <= :now
        AND l.id > :afterId
        AND NOT EXISTS (
            SELECT 1 FROM Ledger e
            WHERE e.referenceLedger.id = l.id
            AND e.entryType = vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType.EXPIRE
        )
        GROUP BY l.id, l.pointsDelta
        HAVING (l.pointsDelta - COALESCE(SUM(la.points), 0L)) > 0
        ORDER BY l.id ASC
        """
    )
    List<Long> findExpiredEarnLotIds(@Param("now") Instant now, @Param("afterId") Long afterId, Pageable pageable);

    @Query("SELECT l.wallet.id FROM Ledger l WHERE l.id = :id")
    Optional<Long> findWalletIdById(@Param("id") Long id);

    boolean existsByReferenceLedgerIdAndEntryType(Long referenceLedgerId, vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType entryType);

    @Query(
        """
        select l from Ledger l
        where l.entryType in (
            vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType.EARN,
            vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType.REDEEM
        )
          and l.createdAt >= :start
          and l.createdAt < :end
        order by l.createdAt asc, l.id asc
        """
    )
    List<Ledger> findEarnAndRedeemForReport(@Param("start") Instant start, @Param("end") Instant end);
}
