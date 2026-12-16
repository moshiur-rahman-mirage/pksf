package loan.backend.loan;

import jakarta.persistence.*;
import loan.backend.branch.Branch;
import loan.backend.common.entity.BaseEntity;
import loan.backend.member.Member;
import loan.backend.product.InstallmentFrequency;
import loan.backend.product.InterestMethod;
import loan.backend.product.LoanProduct;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "loan")
@Getter
@Setter
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
public class Loan extends BaseEntity {

    @ToString.Include
    @Column(name = "loan_no", nullable = false, unique = true, length = 50)
    private String loanNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private LoanProduct product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Column(name = "requested_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal requestedAmount;

    @Column(name = "approved_amount", precision = 15, scale = 2)
    private BigDecimal approvedAmount;

    @Column(name = "tenure", nullable = false)
    private int tenure;

    @Column(name = "purpose", nullable = false, length = 255)
    private String purpose;

    @Column(name = "guarantor_name", nullable = false, length = 100)
    private String guarantorName;

    @Column(name = "guarantor_phone", nullable = false, length = 20)
    private String guarantorPhone;

    @Column(name = "guarantor_relation", length = 50)
    private String guarantorRelation;

    @ToString.Include
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private LoanStatus status = LoanStatus.DRAFT;

    @Column(name = "rate_pa", nullable = false, precision = 5, scale = 2)
    private BigDecimal ratePa;

    @Enumerated(EnumType.STRING)
    @Column(name = "interest_method", nullable = false, length = 20)
    private InterestMethod interestMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "frequency", nullable = false, length = 20)
    private InstallmentFrequency frequency;

    @Column(name = "processing_fee_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal processingFeePct;

    @Column(name = "late_fee_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal lateFeePct = BigDecimal.ZERO;

    @Column(name = "grace_days", nullable = false)
    private int graceDays;

    /** Installments and late fees still owed. Null until the loan is disbursed. */
    @Column(name = "outstanding_amount", precision = 15, scale = 2)
    private BigDecimal outstandingAmount;

    @Column(name = "applied_by", nullable = false, length = 100)
    private String appliedBy;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "decided_by", length = 100)
    private String decidedBy;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    @Column(name = "decision_reason", length = 500)
    private String decisionReason;

    @Column(name = "disbursed_by", length = 100)
    private String disbursedBy;

    @Column(name = "disbursed_on")
    private LocalDate disbursedOn;

    @Enumerated(EnumType.STRING)
    @Column(name = "disbursement_method", length = 10)
    private DisbursementMethod disbursementMethod;

    @Column(name = "disbursement_ref", length = 100)
    private String disbursementRef;

    @Column(name = "processing_fee", precision = 15, scale = 2)
    private BigDecimal processingFee;

    @Column(name = "total_interest", precision = 15, scale = 2)
    private BigDecimal totalInterest;

    @Column(name = "total_payable", precision = 15, scale = 2)
    private BigDecimal totalPayable;

    /** The amount the loan is really made for: the approved amount if there is one, else the requested one. */
    public BigDecimal effectiveAmount() {
        return approvedAmount != null ? approvedAmount : requestedAmount;
    }
}
