package loan.backend.po;

import loan.backend.po.dto.CreatePoRequest;
import loan.backend.po.dto.PoResponse;
import loan.backend.po.dto.UpdatePoRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface PoMapper {

    /** New POs start ACTIVE (entity default). A missing credit limit becomes 0. */
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "creditLimit", source = "creditLimit", defaultValue = "0")
    PO toEntity(CreatePoRequest request);

    /** Code and status are not changed by an update. */
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "status", ignore = true)
    void updateEntity(UpdatePoRequest request, @MappingTarget PO po);

    PoResponse toResponse(PO po);
}
