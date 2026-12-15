package loan.backend.officer.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** User, branch, employee code and status are not changed here. Fields left null are not changed. */
public record UpdateOfficerRequest(
        @Size(max = 100)
        @Pattern(regexp = ".*\\S.*", message = "must not be blank")
        String fullName,

        @Size(max = 20)
        @Pattern(regexp = "^\\+?[0-9]{6,19}$", message = "must be a valid phone number")
        String phone,

        LocalDate joinedOn
) {}
