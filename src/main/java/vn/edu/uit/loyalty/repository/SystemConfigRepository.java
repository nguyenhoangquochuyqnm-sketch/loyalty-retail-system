package vn.edu.uit.loyalty.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.SystemConfig;

/**
 * Spring Data JPA repository for the SystemConfig entity.
 */
@Repository
public interface SystemConfigRepository extends JpaRepository<SystemConfig, Long>, JpaSpecificationExecutor<SystemConfig> {
    default Optional<SystemConfig> findOneWithEagerRelationships(Long id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<SystemConfig> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<SystemConfig> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select systemConfig from SystemConfig systemConfig left join fetch systemConfig.updatedBy",
        countQuery = "select count(systemConfig) from SystemConfig systemConfig"
    )
    Page<SystemConfig> findAllWithToOneRelationships(Pageable pageable);

    @Query("select systemConfig from SystemConfig systemConfig left join fetch systemConfig.updatedBy")
    List<SystemConfig> findAllWithToOneRelationships();

    @Query("select systemConfig from SystemConfig systemConfig left join fetch systemConfig.updatedBy where systemConfig.id =:id")
    Optional<SystemConfig> findOneWithToOneRelationships(@Param("id") Long id);

    List<SystemConfig> findAllByOrderByIdAsc();

    Optional<SystemConfig> findByConfigKeyIgnoreCase(String configKey);
}
