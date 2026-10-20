package vn.edu.uit.loyalty.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.MembershipTier;

/**
 * Spring Data JPA repository for the MembershipTier entity.
 */
@Repository
public interface MembershipTierRepository extends JpaRepository<MembershipTier, Long>, JpaSpecificationExecutor<MembershipTier> {
    Optional<MembershipTier> findByNameIgnoreCase(String name);

    Optional<MembershipTier> findFirstByOrderByRankOrderAsc();
}
