package loan.backend.loan.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;

/** approvedAmount is optional. Leave it out to approve the requested amount; it may only be lower (FR-LN-03). */
public record ApproveLoanRequest(
        @DecimalMin("0.01") @Digits(integer = 13, fraction = 2) BigDecimal approvedAmount
) {}
