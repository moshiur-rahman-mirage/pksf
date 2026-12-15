package loan.backend.product.dto;

import jakarta.validation.constraints.NotNull;
import loan.backend.product.ProductStatus;

public record ProductStatusRequest(@NotNull ProductStatus status) {}
