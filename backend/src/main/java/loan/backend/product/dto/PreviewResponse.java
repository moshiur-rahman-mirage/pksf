package loan.backend.product.dto;

import loan.backend.product.InstallmentFrequency;
import loan.backend.product.InterestMethod;
import loan.backend.product.schedule.Installment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PreviewResponse(
        Long productId,
        String productCode,
        BigDecimal amount,
        BigDecimal ratePa,
        InterestMethod interestMethod,
        InstallmentFrequency frequency,
        int tenure,
        LocalDate startDate,
        /** amount x processingFeePct. Charged once; not part of the installments. */
        BigDecimal processingFee,
        BigDecimal totalInterest,
        /** Sum of all installments (principal + interest), without the processing fee. */
        BigDecimal totalPayable,
        List<Installment> installments
) {}
