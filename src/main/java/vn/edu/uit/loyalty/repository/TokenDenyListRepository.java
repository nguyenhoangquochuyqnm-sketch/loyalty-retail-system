package vn.edu.uit.loyalty.repository;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.TokenDenyList;

@Repository
public interface TokenDenyListRepository extends JpaRepository<TokenDenyList, Long> {
    boolean existsByJti(String jti);

    @Modifying
    @Query("delete from TokenDenyList t where t.expiresAt < :now")
    int deleteExpiredTokens(@Param("now") Instant now);
}
