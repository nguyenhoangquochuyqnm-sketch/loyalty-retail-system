package vn.edu.uit.loyalty.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

@Entity
@Table(name = "membership_tier")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MembershipTier implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Column(name = "name", nullable = false, unique = true)
    private String name;

    @NotNull
    @Column(name = "rank_order", nullable = false, unique = true)
    private Integer rankOrder;

    @NotNull
    @Column(name = "threshold", precision = 21, scale = 2, nullable = false)
    private BigDecimal threshold;

    @NotNull
    @Column(name = "point_multiplier", precision = 21, scale = 2, nullable = false)
    private BigDecimal pointMultiplier;

    @NotNull
    @Column(name = "evaluation_months", nullable = false)
    private Integer evaluationMonths;

    @Column(name = "benefits")
    private String benefits;

    @NotNull
    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Version
    @Column(name = "version")
    private Long version;

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MembershipTier)) {
            return false;
        }
        return getId() != null && getId().equals(((MembershipTier) o).getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
