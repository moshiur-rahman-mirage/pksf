package loan.backend.repayment;

import jakarta.persistence.*;
import loan.backend.common.entity.BaseEntity;
import loan.backend.loan.Loan;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "repayment")
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = "loan")
public class Repayment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "loan_id", nullable = false)
    private Loan loan;

    @Column(name = "receipt_no", nullable = false, unique = true, length = 30)
    private String receiptNo;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 10)
    private RepaymentType type = RepaymentType.PAYMENT;

    @Column(name = "amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "paid_on", nullable = false)
    private LocalDate paidOn;

    @Enumerated(EnumType.STRING)
    @Column(name = "method", nullable = false, length = 10)
    private PaymentMethod method;

    @Column(name = "reference", length = 100)
    private String reference;

    @Column(name = "received_by", nullable = false, length = 100)
    private String receivedBy;

    /** True on a PAYMENT that has been cancelled by a REVERSAL entry. */
    @Column(name = "reversed", nullable = false)
    private boolean reversed;

    /** Set on a REVERSAL: the payment it cancels. */
    @Column(name = "reverses_id")
    private Long reversesId;

    @Column(name = "reason", length = 500)
    private String reason;

    @Column(name = "idempotency_key", length = 100)
    private String idempotencyKey;
}
