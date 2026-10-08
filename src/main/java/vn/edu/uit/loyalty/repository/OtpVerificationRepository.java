package vn.edu.uit.loyalty.repository;

import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.OtpVerification;

/**
 * Spring Data JPA repository for the OtpVerification entity.
 */
@SuppressWarnings("unused")
@Repository
public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long>, JpaSpecificationExecutor<OtpVerification> {}
