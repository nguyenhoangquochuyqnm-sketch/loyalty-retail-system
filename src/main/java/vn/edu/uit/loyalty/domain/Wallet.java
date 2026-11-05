package vn.edu.uit.loyalty.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

@Entity
@Table(name = "wallet")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Wallet implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Column(name = "balance_cache", nullable = false)
    private Integer balanceCache;

    @Version
    @Column(name = "version")
    private Long version;

    @NotNull
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @JsonIgnoreProperties(value = { "user", "tier", "wallet" }, allowSetters = true)
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @NotNull
    @JoinColumn(unique = true)
    private Member member;

    // EQUALS & HASHCODE
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Wallet)) {
            return false;
        }
        return getId() != null && getId().equals(((Wallet) o).getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    // HELPERS
    public void addPoints(int points) {
        if (points > 0) {
            this.balanceCache = (this.balanceCache == null ? 0 : this.balanceCache) + points;
            this.updatedAt = Instant.now();
        }
    }

    public void deductPoints(int points) {
        if (points > 0) {
            if (this.balanceCache == null || this.balanceCache < points) {
                throw new RuntimeException("Not enough points");
            }
            this.balanceCache = (this.balanceCache == null ? 0 : this.balanceCache) - points;
            this.updatedAt = Instant.now();
        }
    }
}
