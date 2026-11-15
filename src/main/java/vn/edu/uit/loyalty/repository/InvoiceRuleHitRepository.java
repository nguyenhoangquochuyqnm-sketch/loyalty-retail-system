package vn.edu.uit.loyalty.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.InvoiceRuleHit;

/**
 * Spring Data JPA repository for the InvoiceRuleHit entity.
 */
@Repository
public interface InvoiceRuleHitRepository extends JpaRepository<InvoiceRuleHit, Long>, JpaSpecificationExecutor<InvoiceRuleHit> {
    boolean existsByRuleId(Long ruleId);

    default Optional<InvoiceRuleHit> findOneWithEagerRelationships(Long id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<InvoiceRuleHit> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<InvoiceRuleHit> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select invoiceRuleHit from InvoiceRuleHit invoiceRuleHit left join fetch invoiceRuleHit.invoice left join fetch invoiceRuleHit.rule",
        countQuery = "select count(invoiceRuleHit) from InvoiceRuleHit invoiceRuleHit"
    )
    Page<InvoiceRuleHit> findAllWithToOneRelationships(Pageable pageable);

    @Query(
        "select invoiceRuleHit from InvoiceRuleHit invoiceRuleHit left join fetch invoiceRuleHit.invoice left join fetch invoiceRuleHit.rule"
    )
    List<InvoiceRuleHit> findAllWithToOneRelationships();

    @Query(
        "select invoiceRuleHit from InvoiceRuleHit invoiceRuleHit left join fetch invoiceRuleHit.invoice left join fetch invoiceRuleHit.rule where invoiceRuleHit.id =:id"
    )
    Optional<InvoiceRuleHit> findOneWithToOneRelationships(@Param("id") Long id);
}
