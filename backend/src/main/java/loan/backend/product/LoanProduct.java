package loan.backend.product;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import loan.backend.common.entity.BaseEntity;
import loan.backend.member.Gender;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "loan_product")
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = "allowedTenures")
public class LoanProduct extends BaseEntity {

    @Column(name = "code", nullable = false, unique = true, length = 20)
    private String code;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "min_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal minAmount;

    @Column(name = "max_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal maxAmount;

    /** Interest rate, percent per annum (12.00 means 12%). */
    @Column(name = "rate_pa", nullable = false, precision = 5, scale = 2)
    private BigDecimal ratePa;

    @Enumerated(EnumType.STRING)
    @Column(name = "interest_method", nullable = false, length = 20)
    private InterestMethod interestMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "frequency", nullable = false, length = 20)
    private InstallmentFrequency frequency;

    /** Allowed number of installments, e.g. 12, 24, 36. */
    @ElementCollection
    @CollectionTable(name = "loan_product_tenure", joinColumns = @JoinColumn(name = "product_id"))
    @Column(name = "tenure", nullable = false)
    private Set<Integer> allowedTenures = new HashSet<>();

    @Column(name = "processing_fee_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal processingFeePct = BigDecimal.ZERO;

    @Column(name = "late_fee_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal lateFeePct = BigDecimal.ZERO;

    @Column(name = "grace_days", nullable = false)
    private int graceDays = 0;

    @Column(name = "min_age")
    private Integer minAge;

    @Column(name = "max_age")
    private Integer maxAge;

    @Enumerated(EnumType.STRING)
    @Column(name = "eligible_gender", length = 10)
    private Gender eligibleGender;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ProductStatus status = ProductStatus.ACTIVE;
}
