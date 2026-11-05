package vn.edu.uit.loyalty.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.Reward;
import vn.edu.uit.loyalty.domain.enumeration.RewardStatus;

@Repository
public interface RewardRepository extends JpaRepository<Reward, Long>, JpaSpecificationExecutor<Reward> {
    Page<Reward> findByStatus(RewardStatus status, Pageable pageable);
}
