package vn.edu.uit.loyalty.repository;

import java.util.List;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;

@Repository
public interface StoreRepository extends JpaRepository<Store, Long>, JpaSpecificationExecutor<Store> {
    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    List<Store> findByStatusOrderByIdAsc(StoreStatus status);
}
