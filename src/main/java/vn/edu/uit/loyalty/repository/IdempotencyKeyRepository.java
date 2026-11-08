package vn.edu.uit.loyalty.repository;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.IdempotencyKey;

@Repository
public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, Long>, JpaSpecificationExecutor<IdempotencyKey> {
    Optional<IdempotencyKey> findByIdKeyAndMemberIdAndExpiresAtAfter(String idKey, Long memberId, Instant now);

    @Modifying
    @Query("DELETE FROM IdempotencyKey ik WHERE ik.expiresAt <= :cutoff")
    int deleteExpiredKeys(@Param("cutoff") Instant cutoff);
}
