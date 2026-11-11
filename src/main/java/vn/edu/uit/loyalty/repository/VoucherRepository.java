package vn.edu.uit.loyalty.repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.enumeration.VoucherStatus;

@Repository
public interface VoucherRepository extends JpaRepository<Voucher, Long>, JpaSpecificationExecutor<Voucher> {
    @EntityGraph(attributePaths = { "reward", "invoice" })
    Page<Voucher> findAll(Specification<Voucher> spec, Pageable pageable);

    @Query(
        """
        SELECT v
        FROM Voucher v
        WHERE v.invoice.id = :invoiceId
        AND v.status = :status
        """
    )
    Optional<Voucher> findByInvoiceIdAndStatus(@Param("invoiceId") Long invoiceId, @Param("status") VoucherStatus status);

    Optional<Voucher> findByCode(UUID code);

    boolean existsByRewardId(Long rewardId);

    @Modifying(clearAutomatically = true)
    @Query(
        value = """
        UPDATE voucher
        SET status = 'PENDING_USE',
            invoice_id = :invoiceId,
            locked_at = :now,
            lock_expires_at = :lockExpiresAt
        WHERE id = :voucherId
          AND member_id = :memberId
          AND expiry_date > :now
          AND (status = 'ACTIVE'
               OR (status = 'PENDING_USE' AND lock_expires_at < :now))
        """,
        nativeQuery = true
    )
    int atomicLockUpdate(
        @Param("voucherId") Long voucherId,
        @Param("invoiceId") Long invoiceId,
        @Param("memberId") Long memberId,
        @Param("now") Instant now,
        @Param("lockExpiresAt") Instant lockExpiresAt
    );

    @Modifying(flushAutomatically = true)
    @Query(
        value = """
        UPDATE voucher
        SET status = 'ACTIVE',
            invoice_id = NULL,
            locked_at = NULL,
            lock_expires_at = NULL
        WHERE id = :voucherId
          AND invoice_id = :invoiceId
          AND status = 'PENDING_USE'
        """,
        nativeQuery = true
    )
    int releaseVoucher(@Param("voucherId") Long voucherId, @Param("invoiceId") Long invoiceId);

    @Modifying(flushAutomatically = true)
    @Query(
        value = """
        UPDATE voucher
        SET status = 'ACTIVE',
            invoice_id = NULL,
            locked_at = NULL,
            lock_expires_at = NULL
        WHERE invoice_id = :invoiceId
          AND status = 'PENDING_USE'
        """,
        nativeQuery = true
    )
    int releaseVouchersByInvoice(@Param("invoiceId") Long invoiceId);
}
