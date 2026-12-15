package loan.backend.product.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import loan.backend.member.Gender;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Code, interest method and frequency are immutable (they define how schedules are built).
 * Fields left null are not changed. Status changes go through PATCH /loan-products/{id}/status.
 */
public record UpdateProductRequest(
        @Size(max = 100)
        @Pattern(regexp = ".*\\S.*", message = "must not be blank")
        String name,

        @DecimalMin("0.01") BigDecimal minAmount,
        @DecimalMin("0.01") BigDecimal maxAmount,
        @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal ratePa,

        /** If given, replaces the whole set. Must not be empty. */
        @Size(min = 1) Set<@Min(1) @Max(520) Integer> allowedTenures,

        @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal processingFeePct,
        @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal lateFeePct,
        @Min(0) @Max(365) Integer graceDays,

        @Min(0) @Max(120) Integer minAge,
        @Min(0) @Max(120) Integer maxAge,
        Gender eligibleGender
) {}
