package loan.backend.product.dto;

import loan.backend.member.Gender;
import loan.backend.product.InstallmentFrequency;
import loan.backend.product.InterestMethod;
import loan.backend.product.ProductStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ProductResponse(
        Long id,
        String code,
        String name,
        BigDecimal minAmount,
        BigDecimal maxAmount,
        BigDecimal ratePa,
        InterestMethod interestMethod,
        InstallmentFrequency frequency,
        List<Integer> allowedTenures,
        BigDecimal processingFeePct,
        BigDecimal lateFeePct,
        int graceDays,
        Integer minAge,
        Integer maxAge,
        Gender eligibleGender,
        ProductStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
