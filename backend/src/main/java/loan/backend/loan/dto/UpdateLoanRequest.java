package loan.backend.loan.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Full replacement of the editable fields. Allowed only while the loan is DRAFT or RETURNED. */
public record UpdateLoanRequest(
        @NotNull @DecimalMin("0.01") @Digits(integer = 13, fraction = 2) BigDecimal amount,
        @NotNull @Min(1) Integer tenure,
        @NotBlank @Size(max = 255) String purpose,
        @NotBlank @Size(max = 100) String guarantorName,
        @NotBlank @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "invalid phone number") String guarantorPhone,
        @Size(max = 50) String guarantorRelation
) {}
