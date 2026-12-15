package loan.backend.member.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import loan.backend.member.Gender;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Full replacement (PUT). Member number and NID are immutable.
 * A branch transfer is allowed by sending a different branchId.
 */
public record UpdateMemberRequest(
        @NotNull Long branchId,

        @NotBlank @Size(max = 100) String nameEn,
        @Size(max = 100) String nameBn,
        @Size(max = 100) String fatherName,

        @NotNull @Past LocalDate dob,
        @NotNull Gender gender,

        @NotBlank
        @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "invalid phone number")
        String phone,

        @Size(max = 255) String address,
        @Size(max = 100) String occupation,

        @DecimalMin("0.00") @Digits(integer = 10, fraction = 2)
        BigDecimal monthlyIncome
) {}
