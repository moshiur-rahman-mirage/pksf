package loan.backend.member.dto;

import jakarta.validation.constraints.NotNull;
import loan.backend.member.MemberStatus;

public record MemberStatusRequest(@NotNull MemberStatus status) {}
