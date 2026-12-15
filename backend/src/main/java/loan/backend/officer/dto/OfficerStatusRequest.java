package loan.backend.officer.dto;

import jakarta.validation.constraints.NotNull;
import loan.backend.officer.OfficerStatus;

public record OfficerStatusRequest(@NotNull OfficerStatus status) {}
