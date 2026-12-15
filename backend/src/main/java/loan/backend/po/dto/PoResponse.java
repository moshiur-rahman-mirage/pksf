package loan.backend.po.dto;

import loan.backend.po.PO;
import loan.backend.po.POStatus;
import loan.backend.po.POType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record PoResponse(
        Long id,
        String code,
        String name,
        String registrationNo,
        POType type,
        String division,
        String district,
        String upazila,
        String address,
        String contactName,
        String phone,
        String email,
        String website,
        POStatus status,
        LocalDate joinedOn,
        BigDecimal creditLimit,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static PoResponse from(PO p) {
        return new PoResponse(
                p.getId(), p.getCode(), p.getName(), p.getRegistrationNo(), p.getType(),
                p.getDivision(), p.getDistrict(), p.getUpazila(), p.getAddress(),
                p.getContactName(), p.getPhone(), p.getEmail(), p.getWebsite(),
                p.getStatus(), p.getJoinedOn(), p.getCreditLimit(),
                p.getCreatedAt(), p.getUpdatedAt());
    }
}
