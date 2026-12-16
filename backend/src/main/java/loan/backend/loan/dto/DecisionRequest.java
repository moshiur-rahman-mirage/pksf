package loan.backend.loan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Used by reject and return: a reason is mandatory. */
public record DecisionRequest(@NotBlank @Size(max = 500) String reason) {}
