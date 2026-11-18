package vn.edu.uit.loyalty.repository;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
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
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long>, JpaSpecificationExecutor<Invoice> {
    @EntityGraph(attributePaths = { "store", "member" })
    Page<Invoice> findAll(Specification<Invoice> spec, Pageable pageable);

    @EntityGraph(attributePaths = { "member", "store", "cashier" })
    Optional<Invoice> findWithRelationshipsById(Long id);

    @EntityGraph(attributePaths = { "member", "store", "cashier" })
    List<Invoice> findAllWithRelationshipsBy();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Invoice i where i.id = :id")
    Optional<Invoice> findForUpdateById(@Param("id") Long id);

    long countByInvoiceNoStartingWith(String prefix);

    boolean existsByCashierId(Long cashierId);

    @Query("select i from Invoice i where i.status = :status and i.createdAt < :cutoff")
    List<Invoice> findByStatusAndCreatedAtBefore(@Param("status") InvoiceStatus status, @Param("cutoff") Instant cutoff);

    @Query(
        """
        select coalesce(sum(i.total), 0)
        from Invoice i
        where i.member.id = :memberId
        and i.status = vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus.PAID
        and i.paidAt >= :start
        """
    )
    BigDecimal sumTotalByMemberIdAndPaidAtAfter(@Param("memberId") Long memberId, @Param("start") Instant start);

    @Query(
        """
        select i.id from Invoice i
        where i.status = :status and i.createdAt < :cutoff
        order by i.createdAt
        """
    )
    List<Long> findIdsByStatusAndCreatedAtBefore(@Param("status") InvoiceStatus status, @Param("cutoff") Instant cutoff, Pageable pageable);

    @Query(
        """
        select i from Invoice i
        join fetch i.store s
        where i.status = vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus.PAID
          and i.paidAt >= :start
          and i.paidAt < :end
          and s.id in :storeIds
        order by i.paidAt asc, i.id asc
        """
    )
    List<Invoice> findPaidInvoicesForReport(
        @Param("start") Instant start,
        @Param("end") Instant end,
        @Param("storeIds") Collection<Long> storeIds
    );
}
