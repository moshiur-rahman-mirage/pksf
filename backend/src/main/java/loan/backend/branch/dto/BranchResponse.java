package loan.backend.branch.dto;

import loan.backend.branch.Branch;
import loan.backend.branch.BranchStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record BranchResponse(
        Long id,
        Long poId,
        String poName,
        String code,
        String name,
        String address,
        LocalDate openedOn,
        BranchStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    /** Call inside a transaction: poName loads the lazy PO. */
    public static BranchResponse from(Branch b) {
        return new BranchResponse(
                b.getId(), b.getPo().getId(), b.getPo().getName(),
                b.getCode(), b.getName(), b.getAddress(), b.getOpenedOn(),
                b.getStatus(), b.getCreatedAt(), b.getUpdatedAt());
    }
}
