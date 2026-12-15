package loan.backend.officer;

import loan.backend.officer.dto.CreateOfficerRequest;
import loan.backend.officer.dto.OfficerResponse;
import loan.backend.officer.dto.UpdateOfficerRequest;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OfficerMapper {

    /** The service must set user and branch before saving. Status stays ACTIVE. */
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "branch", ignore = true)
    @Mapping(target = "status", ignore = true)
    FieldOfficer toEntity(CreateOfficerRequest request);

    /** Partial update: null fields are skipped. User, branch, code and status never change here. */
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "branch", ignore = true)
    @Mapping(target = "employeeCode", ignore = true)
    @Mapping(target = "status", ignore = true)
    void updateEntity(UpdateOfficerRequest request, @MappingTarget FieldOfficer officer);

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "username", source = "user.username")
    @Mapping(target = "branchId", source = "branch.id")
    @Mapping(target = "branchName", source = "branch.name")
    @Mapping(target = "poId", source = "branch.po.id")
    OfficerResponse toResponse(FieldOfficer officer);
}
