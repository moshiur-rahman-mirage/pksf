package loan.backend.po.dto;

import jakarta.validation.constraints.NotNull;
import loan.backend.po.POStatus;

public record PoStatusRequest(@NotNull POStatus status) {}
