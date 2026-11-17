package vn.edu.uit.loyalty.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.uit.loyalty.domain.RefreshToken;

/**
 * Spring Data JPA repository for the RefreshToken entity.
 */
@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long>, JpaSpecificationExecutor<RefreshToken> {
    @Query(
        value = "select refreshToken from RefreshToken refreshToken left join fetch refreshToken.user",
        countQuery = "select count(refreshToken) from RefreshToken refreshToken"
    )
    Page<RefreshToken> findAllWithEagerRelationships(Pageable pageable);

    @Query("select refreshToken from RefreshToken refreshToken left join fetch refreshToken.user")
    List<RefreshToken> findAllWithEagerRelationships();

    @Query("select refreshToken from RefreshToken refreshToken left join fetch refreshToken.user where refreshToken.id = :id")
    Optional<RefreshToken> findOneWithEagerRelationships(@Param("id") Long id);

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    // Eagerly fetch user and associated store & member for checking status and
    // building claims
    @Query(
        "select r from RefreshToken r " +
            "join fetch r.user u " +
            "left join fetch u.store " +
            "left join fetch u.member " +
            "where r.tokenHash = :tokenHash"
    )
    Optional<RefreshToken> findByTokenHashWithUser(@Param("tokenHash") String tokenHash);

    @Modifying
    @Query("update RefreshToken r set r.revokedAt = :now where r.id = :id and r.revokedAt is null")
    int revokeIfActive(@Param("id") Long id, @Param("now") Instant now);

    // Revoke all tokens for a user (Account lock / Reuse detection)
    @Modifying
    @Query("update RefreshToken r set r.revokedAt = :now where r.user.id = :userId and r.revokedAt is null")
    int revokeAllByUserId(@Param("userId") Long userId, @Param("now") Instant now);

    // Scheduled cleanup: delete expired or old revoked tokens
    @Modifying
    @Query("delete from RefreshToken r where r.expiresAt < :threshold or (r.revokedAt is not null and r.revokedAt < :threshold)")
    int deleteOldTokens(@Param("threshold") Instant threshold);

    @Modifying
    @Query("delete from RefreshToken r where r.user.id = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);
}
