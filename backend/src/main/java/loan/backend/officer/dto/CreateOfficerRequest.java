package loan.backend.officer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** The branch comes from the URL: POST /branches/{branchId}/officers. */
public record CreateOfficerRequest(
        @NotNull Long userId,

        @NotBlank
        @Pattern(regexp = "^[A-Z0-9_-]{2,20}$",
                message = "must be 2-20 characters: A-Z, 0-9, _ or -")
        String employeeCode,

        @NotBlank @Size(max = 100) String fullName,

        @Size(max = 20)
        @Pattern(regexp = "^\\+?[0-9]{6,19}$", message = "must be a valid phone number")
        String phone,

        LocalDate joinedOn
) {}
