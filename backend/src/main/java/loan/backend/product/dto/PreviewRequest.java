package loan.backend.product.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PreviewRequest(
        @NotNull @DecimalMin("0.01") @Digits(integer = 13, fraction = 2) BigDecimal amount,

        /** Number of installments. Must be one of the product's allowed tenures. */
        @NotNull @Min(1) Integer tenure,

        /** Optional. Defaults to today. The first installment is due one period later. */
        LocalDate startDate
) {}
