package loan.backend.repayment;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** How one repayment was split over one installment: late fee, interest, principal. */
@Entity
@Table(name = "repayment_allocation")
@Getter
@Setter
@NoArgsConstructor
public class RepaymentAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "repayment_id", nullable = false)
    private Long repaymentId;

    @Column(name = "installment_no", nullable = false)
    private int installmentNo;

    @Column(name = "fee_part", nullable = false, precision = 15, scale = 2)
    private BigDecimal feePart = BigDecimal.ZERO;

    @Column(name = "interest_part", nullable = false, precision = 15, scale = 2)
    private BigDecimal interestPart = BigDecimal.ZERO;

    @Column(name = "principal_part", nullable = false, precision = 15, scale = 2)
    private BigDecimal principalPart = BigDecimal.ZERO;
}
