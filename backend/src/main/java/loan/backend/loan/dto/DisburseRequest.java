package loan.backend.loan.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import loan.backend.loan.DisbursementMethod;

import java.time.LocalDate;

public record DisburseRequest(
        @NotNull DisbursementMethod method,
        @Size(max = 100) String reference,
        /** Optional, defaults to today. The first installment is due one period after this date. */
        @PastOrPresent LocalDate date
) {}
