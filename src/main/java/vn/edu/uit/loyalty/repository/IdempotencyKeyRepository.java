package vn.edu.uit.loyalty.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.IdempotencyKey;

/**
 * Spring Data JPA repository for the IdempotencyKey entity.
 */
@Repository
public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, Long>, JpaSpecificationExecutor<IdempotencyKey> {
    default Optional<IdempotencyKey> findOneWithEagerRelationships(Long id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<IdempotencyKey> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<IdempotencyKey> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select idempotencyKey from IdempotencyKey idempotencyKey left join fetch idempotencyKey.member",
        countQuery = "select count(idempotencyKey) from IdempotencyKey idempotencyKey"
    )
    Page<IdempotencyKey> findAllWithToOneRelationships(Pageable pageable);

    @Query("select idempotencyKey from IdempotencyKey idempotencyKey left join fetch idempotencyKey.member")
    List<IdempotencyKey> findAllWithToOneRelationships();

    @Query("select idempotencyKey from IdempotencyKey idempotencyKey left join fetch idempotencyKey.member where idempotencyKey.id =:id")
    Optional<IdempotencyKey> findOneWithToOneRelationships(@Param("id") Long id);
}
