package loan.backend.loan;

import jakarta.persistence.*;
import loan.backend.common.entity.BaseEntity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "loan_schedule")
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = "loan")
public class LoanSchedule extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "loan_id", nullable = false)
    private Loan loan;

    @Column(name = "installment_no", nullable = false)
    private int installmentNo;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "principal_due", nullable = false, precision = 15, scale = 2)
    private BigDecimal principalDue;

    @Column(name = "interest_due", nullable = false, precision = 15, scale = 2)
    private BigDecimal interestDue;

    @Column(name = "total_due", nullable = false, precision = 15, scale = 2)
    private BigDecimal totalDue;

    @Column(name = "outstanding", nullable = false, precision = 15, scale = 2)
    private BigDecimal outstanding;

    @Column(name = "paid_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(name = "late_fee_due", nullable = false, precision = 15, scale = 2)
    private BigDecimal lateFeeDue = BigDecimal.ZERO;

    @Column(name = "paid_fee", nullable = false, precision = 15, scale = 2)
    private BigDecimal paidFee = BigDecimal.ZERO;

    @Column(name = "paid_interest", nullable = false, precision = 15, scale = 2)
    private BigDecimal paidInterest = BigDecimal.ZERO;

    @Column(name = "paid_principal", nullable = false, precision = 15, scale = 2)
    private BigDecimal paidPrincipal = BigDecimal.ZERO;

    @Column(name = "status", nullable = false, length = 10)
    private String status = "PENDING";

    public BigDecimal remainingFee() {
        return lateFeeDue.subtract(paidFee);
    }

    public BigDecimal remainingInterest() {
        return interestDue.subtract(paidInterest);
    }

    public BigDecimal remainingPrincipal() {
        return principalDue.subtract(paidPrincipal);
    }

    public BigDecimal remaining() {
        return remainingFee().add(remainingInterest()).add(remainingPrincipal());
    }
}
