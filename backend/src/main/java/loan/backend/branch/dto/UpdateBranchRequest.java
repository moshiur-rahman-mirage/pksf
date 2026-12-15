package loan.backend.branch.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import loan.backend.branch.BranchStatus;

import java.time.LocalDate;

/** Code and PO are immutable. Fields left null are not changed. */
public record UpdateBranchRequest(
        @Size(max = 100)
        @Pattern(regexp = ".*\\S.*", message = "must not be blank")
        String name,

        @Size(max = 255) String address,
        LocalDate openedOn,
        BranchStatus status
) {}
