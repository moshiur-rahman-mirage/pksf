package loan.backend.product.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import loan.backend.member.Gender;
import loan.backend.product.InstallmentFrequency;
import loan.backend.product.InterestMethod;

import java.math.BigDecimal;
import java.util.Set;

public record CreateProductRequest(
        @NotBlank
        @Pattern(regexp = "^[A-Z0-9_-]{2,20}$",
                message = "must be 2-20 characters: A-Z, 0-9, _ or -")
        String code,

        @NotBlank @Size(max = 100) String name,

        @NotNull @DecimalMin("0.01") BigDecimal minAmount,
        @NotNull @DecimalMin("0.01") BigDecimal maxAmount,

        /** Percent per annum, e.g. 12 means 12%. */
        @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal ratePa,

        @NotNull InterestMethod interestMethod,
        @NotNull InstallmentFrequency frequency,

        /** Allowed numbers of installments, e.g. [12, 24, 36]. */
        @NotEmpty Set<@NotNull @Min(1) @Max(520) Integer> allowedTenures,

        @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal processingFeePct,
        @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal lateFeePct,
        @Min(0) @Max(365) Integer graceDays,

        @Min(0) @Max(120) Integer minAge,
        @Min(0) @Max(120) Integer maxAge,
        Gender eligibleGender
) {}
