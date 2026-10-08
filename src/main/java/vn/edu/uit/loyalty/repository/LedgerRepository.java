package vn.edu.uit.loyalty.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.Ledger;

/**
 * Spring Data JPA repository for the Ledger entity.
 */
@Repository
public interface LedgerRepository extends JpaRepository<Ledger, Long>, JpaSpecificationExecutor<Ledger> {
    default Optional<Ledger> findOneWithEagerRelationships(Long id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<Ledger> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<Ledger> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select ledger from Ledger ledger left join fetch ledger.invoice left join fetch ledger.voucher",
        countQuery = "select count(ledger) from Ledger ledger"
    )
    Page<Ledger> findAllWithToOneRelationships(Pageable pageable);

    @Query("select ledger from Ledger ledger left join fetch ledger.invoice left join fetch ledger.voucher")
    List<Ledger> findAllWithToOneRelationships();

    @Query("select ledger from Ledger ledger left join fetch ledger.invoice left join fetch ledger.voucher where ledger.id =:id")
    Optional<Ledger> findOneWithToOneRelationships(@Param("id") Long id);
}
