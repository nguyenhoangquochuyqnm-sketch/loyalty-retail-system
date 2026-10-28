package vn.edu.uit.loyalty.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.enumeration.VoucherStatus;

@Repository
public interface VoucherRepository extends JpaRepository<Voucher, Long>, JpaSpecificationExecutor<Voucher> {
    default Optional<Voucher> findOneWithEagerRelationships(Long id) {
        return this.findWithRelationshipsById(id);
    }

    default List<Voucher> findAllWithEagerRelationships() {
        return this.findAllWithRelationshipsBy();
    }

    default Page<Voucher> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithRelationshipsBy(pageable);
    }

    @EntityGraph(attributePaths = { "reward", "member", "invoice", "cancelledBy" })
    Optional<Voucher> findWithRelationshipsById(Long id);

    @EntityGraph(attributePaths = { "reward", "member", "invoice", "cancelledBy" })
    List<Voucher> findAllWithRelationshipsBy();

    @EntityGraph(attributePaths = { "reward", "member", "invoice", "cancelledBy" })
    Page<Voucher> findAllWithRelationshipsBy(Pageable pageable);

    @EntityGraph(attributePaths = { "reward", "member", "invoice", "cancelledBy" })
    Page<Voucher> findAll(Pageable pageable);

    @Query(
        """
        SELECT v
        FROM Voucher v
        WHERE v.invoice.id = :invoiceId
        AND v.status = :status
        """
    )
    Optional<Voucher> findByInvoiceIdAndStatus(@Param("invoiceId") Long invoiceId, @Param("status") VoucherStatus status);
}
