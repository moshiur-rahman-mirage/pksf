package loan.backend.member;

import loan.backend.member.dto.CreateMemberRequest;
import loan.backend.member.dto.MemberResponse;
import loan.backend.member.dto.UpdateMemberRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface MemberMapper {

    /**
     * The service must set memberNo (generated) and branch (looked up from
     * request.branchId()) before saving. Status stays ACTIVE.
     */
    @Mapping(target = "memberNo", ignore = true)
    @Mapping(target = "branch", ignore = true)
    @Mapping(target = "status", ignore = true)
    Member toEntity(CreateMemberRequest request);

    /**
     * Member number, NID and status never change here. For a branch transfer
     * the service looks up request.branchId() and sets the branch itself.
     */
    @Mapping(target = "memberNo", ignore = true)
    @Mapping(target = "nid", ignore = true)
    @Mapping(target = "branch", ignore = true)
    @Mapping(target = "status", ignore = true)
    void updateEntity(UpdateMemberRequest request, @MappingTarget Member member);

    /** Full NID: only for users allowed to see personal data. */
    @Mapping(target = "branchId", source = "branch.id")
    @Mapping(target = "branchName", source = "branch.name")
    MemberResponse toResponse(Member member);

    /** NID shows the last 4 digits only (FR-MEM-08). Use for lists. */
    @Mapping(target = "branchId", source = "branch.id")
    @Mapping(target = "branchName", source = "branch.name")
    @Mapping(target = "nid", source = "nid", qualifiedByName = "maskNid")
    MemberResponse toMaskedResponse(Member member);

    @Named("maskNid")
    default String maskNid(String nid) {
        if (nid == null || nid.length() <= 4) {
            return nid;
        }
        return "*".repeat(nid.length() - 4) + nid.substring(nid.length() - 4);
    }
}
