package loan.backend.member.dto;

import loan.backend.member.Gender;
import loan.backend.member.Member;
import loan.backend.member.MemberStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record MemberResponse(
        Long id,
        String memberNo,
        Long branchId,
        String branchName,
        String nameEn,
        String nameBn,
        String fatherName,
        LocalDate dob,
        Gender gender,
        String nid,
        String phone,
        String address,
        String occupation,
        BigDecimal monthlyIncome,
        MemberStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    /** Full NID. Use only for users allowed to see personal data. */
    public static MemberResponse from(Member m) {
        return build(m, m.getNid());
    }

    /** NID shown as last 4 digits only (FR-MEM-08), e.g. "*********3456". */
    public static MemberResponse masked(Member m) {
        return build(m, maskNid(m.getNid()));
    }

    private static MemberResponse build(Member m, String nid) {
        return new MemberResponse(
                m.getId(), m.getMemberNo(),
                m.getBranch().getId(), m.getBranch().getName(),
                m.getNameEn(), m.getNameBn(), m.getFatherName(),
                m.getDob(), m.getGender(), nid, m.getPhone(),
                m.getAddress(), m.getOccupation(), m.getMonthlyIncome(),
                m.getStatus(), m.getCreatedAt(), m.getUpdatedAt());
    }

    private static String maskNid(String nid) {
        if (nid == null || nid.length() <= 4) {
            return nid;
        }
        return "*".repeat(nid.length() - 4) + nid.substring(nid.length() - 4);
    }
}
