package vn.edu.uit.loyalty.repository;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.Invoice;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long>, JpaSpecificationExecutor<Invoice> {
    @EntityGraph(attributePaths = { "member", "store", "cashier" })
    Optional<Invoice> findWithRelationshipsById(Long id);

    @EntityGraph(attributePaths = { "member", "store", "cashier" })
    List<Invoice> findAllWithRelationshipsBy();

    @EntityGraph(attributePaths = { "member", "store", "cashier" })
    Page<Invoice> findAllWithRelationshipsBy(Pageable pageable);

    @Override
    @EntityGraph(attributePaths = { "member", "store", "cashier" })
    Page<Invoice> findAll(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Invoice i where i.id = :id")
    Optional<Invoice> findForUpdateById(@Param("id") Long id);

    long countByInvoiceNoStartingWith(String prefix);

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
}
