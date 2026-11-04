package vn.edu.uit.loyalty.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.Ledger;

@Repository
public interface LedgerRepository extends JpaRepository<Ledger, Long>, JpaSpecificationExecutor<Ledger> {
    boolean existsByInvoiceId(Long invoiceId);

    Optional<Ledger> findByInvoiceId(Long invoiceId);

    @EntityGraph(attributePaths = { "invoice", "voucher" })
    Optional<Ledger> findOneWithEagerRelationshipsById(Long id);

    @EntityGraph(attributePaths = { "invoice", "voucher" })
    List<Ledger> findAllWithEagerRelationshipsBy();

    @EntityGraph(attributePaths = { "invoice", "voucher" })
    Page<Ledger> findAllWithEagerRelationshipsBy(Pageable pageable);
}
