package loan.backend.po.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import loan.backend.po.POType;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Full replacement (PUT). The code is immutable and status has its own endpoint. */
public record UpdatePoRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 50) String registrationNo,
        @NotNull POType type,

        @Size(max = 50) String division,
        @NotBlank @Size(max = 50) String district,
        @Size(max = 50) String upazila,
        @Size(max = 255) String address,

        @Size(max = 100) String contactName,
        @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "invalid phone number")
        String phone,
        @NotBlank @Email @Size(max = 100) String email,
        @Size(max = 100) String website,

        LocalDate joinedOn,

        @NotNull @DecimalMin("0.00") @Digits(integer = 13, fraction = 2)
        BigDecimal creditLimit
) {}
