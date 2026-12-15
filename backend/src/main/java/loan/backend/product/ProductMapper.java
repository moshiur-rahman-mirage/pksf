package loan.backend.product;

import loan.backend.product.dto.CreateProductRequest;
import loan.backend.product.dto.ProductResponse;
import loan.backend.product.dto.UpdateProductRequest;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.util.List;
import java.util.Set;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ProductMapper {

    /** The service sets the tenures. New products start ACTIVE; missing fees and grace days become 0. */
    @Mapping(target = "allowedTenures", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "processingFeePct", source = "processingFeePct", defaultValue = "0")
    @Mapping(target = "lateFeePct", source = "lateFeePct", defaultValue = "0")
    @Mapping(target = "graceDays", source = "graceDays", defaultValue = "0")
    LoanProduct toEntity(CreateProductRequest request);

    /** Partial update: null fields are skipped. The service replaces the tenures when given. */
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "interestMethod", ignore = true)
    @Mapping(target = "frequency", ignore = true)
    @Mapping(target = "allowedTenures", ignore = true)
    @Mapping(target = "status", ignore = true)
    void updateEntity(UpdateProductRequest request, @MappingTarget LoanProduct product);

    ProductResponse toResponse(LoanProduct product);

    /** Tenures are shown in ascending order. */
    default List<Integer> sortTenures(Set<Integer> tenures) {
        return tenures == null ? List.of() : tenures.stream().sorted().toList();
    }
}
