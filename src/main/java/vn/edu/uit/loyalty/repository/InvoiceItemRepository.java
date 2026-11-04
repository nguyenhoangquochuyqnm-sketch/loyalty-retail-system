package vn.edu.uit.loyalty.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.InvoiceItem;

@Repository
public interface InvoiceItemRepository extends JpaRepository<InvoiceItem, Long>, JpaSpecificationExecutor<InvoiceItem> {
    default Optional<InvoiceItem> findOneWithEagerRelationships(Long id) {
        return this.findWithRelationshipsById(id);
    }

    default List<InvoiceItem> findAllWithEagerRelationships() {
        return this.findAllWithRelationshipsBy();
    }

    default Page<InvoiceItem> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithRelationshipsBy(pageable);
    }

    @EntityGraph(attributePaths = { "invoice", "product" })
    Optional<InvoiceItem> findWithRelationshipsById(Long id);

    @EntityGraph(attributePaths = { "invoice", "product" })
    List<InvoiceItem> findAllWithRelationshipsBy();

    @EntityGraph(attributePaths = { "invoice", "product" })
    Page<InvoiceItem> findAllWithRelationshipsBy(Pageable pageable);

    @Override
    @EntityGraph(attributePaths = { "invoice", "product" })
    Page<InvoiceItem> findAll(Specification<InvoiceItem> spec, Pageable pageable);

    @Query(
        """
        select ii
        from InvoiceItem ii
        left join fetch ii.product
        where ii.invoice.id = :invoiceId
        order by ii.id
        """
    )
    List<InvoiceItem> findAllByInvoiceIdWithProduct(@Param("invoiceId") Long invoiceId);

    Optional<InvoiceItem> findByIdAndInvoiceId(Long id, Long invoiceId);
}
