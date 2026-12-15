package loan.backend.branch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** The PO comes from the URL: POST /pos/{poId}/branches. */
public record CreateBranchRequest(
        @NotBlank
        @Pattern(regexp = "^[A-Z0-9_-]{2,20}$",
                message = "must be 2-20 characters: A-Z, 0-9, _ or -")
        String code,

        @NotBlank @Size(max = 100) String name,
        @Size(max = 255) String address,
        LocalDate openedOn
) {}
