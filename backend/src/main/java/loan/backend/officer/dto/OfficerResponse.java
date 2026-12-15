package loan.backend.officer.dto;

import loan.backend.officer.OfficerStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record OfficerResponse(
        Long id,
        Long userId,
        String username,
        Long branchId,
        String branchName,
        Long poId,
        String employeeCode,
        String fullName,
        String phone,
        LocalDate joinedOn,
        OfficerStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
