package loan.backend.branch;

import loan.backend.branch.dto.BranchResponse;
import loan.backend.branch.dto.CreateBranchRequest;
import loan.backend.branch.dto.UpdateBranchRequest;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface BranchMapper {

    /** The service must set the PO (from the URL) before saving. Status stays ACTIVE. */
    @Mapping(target = "po", ignore = true)
    @Mapping(target = "status", ignore = true)
    Branch toEntity(CreateBranchRequest request);

    /** Partial update: null fields are skipped. Code and PO never change. */
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "po", ignore = true)
    @Mapping(target = "code", ignore = true)
    void updateEntity(UpdateBranchRequest request, @MappingTarget Branch branch);

    @Mapping(target = "poId", source = "po.id")
    @Mapping(target = "poName", source = "po.name")
    BranchResponse toResponse(Branch branch);
}
