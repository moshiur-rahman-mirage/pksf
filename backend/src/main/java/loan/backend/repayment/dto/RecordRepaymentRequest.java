package loan.backend.repayment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import loan.backend.repayment.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RecordRepaymentRequest(
        @NotNull @DecimalMin("0.01") @Digits(integer = 13, fraction = 2) BigDecimal amount,
        @NotNull PaymentMethod method,
        @Size(max = 100) String reference,
        /** Optional, defaults to today. */
        @PastOrPresent LocalDate paidOn
) {}
