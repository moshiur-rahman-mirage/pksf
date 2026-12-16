package loan.backend.loan.dto;

import loan.backend.loan.DisbursementMethod;
import loan.backend.loan.Loan;
import loan.backend.loan.LoanStatus;
import loan.backend.product.InstallmentFrequency;
import loan.backend.product.InterestMethod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record LoanResponse(
        Long id,
        String loanNo,
        Long memberId,
        String memberNo,
        String memberName,
        Long productId,
        String productCode,
        String productName,
        Long branchId,
        String branchName,
        BigDecimal requestedAmount,
        BigDecimal approvedAmount,
        int tenure,
        String purpose,
        String guarantorName,
        String guarantorPhone,
        String guarantorRelation,
        LoanStatus status,
        /** The statuses this loan may move to now. The UI uses it to show only valid actions. */
        List<LoanStatus> nextStatuses,
        BigDecimal ratePa,
        InterestMethod interestMethod,
        InstallmentFrequency frequency,
        String appliedBy,
        LocalDateTime submittedAt,
        String decidedBy,
        LocalDateTime decidedAt,
        String decisionReason,
        String disbursedBy,
        LocalDate disbursedOn,
        DisbursementMethod disbursementMethod,
        String disbursementRef,
        BigDecimal processingFee,
        BigDecimal totalInterest,
        BigDecimal totalPayable,
        BigDecimal outstandingAmount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    /** Call inside a transaction: member, product and branch are lazy. */
    public static LoanResponse from(Loan l) {
        return new LoanResponse(
                l.getId(), l.getLoanNo(),
                l.getMember().getId(), l.getMember().getMemberNo(), l.getMember().getNameEn(),
                l.getProduct().getId(), l.getProduct().getCode(), l.getProduct().getName(),
                l.getBranch().getId(), l.getBranch().getName(),
                l.getRequestedAmount(), l.getApprovedAmount(), l.getTenure(), l.getPurpose(),
                l.getGuarantorName(), l.getGuarantorPhone(), l.getGuarantorRelation(),
                l.getStatus(), l.getStatus().allowedNext().stream().sorted().toList(),
                l.getRatePa(), l.getInterestMethod(), l.getFrequency(),
                l.getAppliedBy(), l.getSubmittedAt(), l.getDecidedBy(), l.getDecidedAt(), l.getDecisionReason(),
                l.getDisbursedBy(), l.getDisbursedOn(), l.getDisbursementMethod(), l.getDisbursementRef(),
                l.getProcessingFee(), l.getTotalInterest(), l.getTotalPayable(), l.getOutstandingAmount(),
                l.getCreatedAt(), l.getUpdatedAt());
    }
}
