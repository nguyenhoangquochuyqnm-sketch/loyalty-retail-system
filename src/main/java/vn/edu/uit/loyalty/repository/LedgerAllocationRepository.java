package vn.edu.uit.loyalty.repository;

import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.LedgerAllocation;

/**
 * Spring Data JPA repository for the LedgerAllocation entity.
 */
@Repository
public interface LedgerAllocationRepository extends JpaRepository<LedgerAllocation, Long>, JpaSpecificationExecutor<LedgerAllocation> {}
