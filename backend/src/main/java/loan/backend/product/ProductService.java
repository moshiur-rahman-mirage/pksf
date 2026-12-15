package loan.backend.product;

import loan.backend.common.exception.BadRequestException;
import loan.backend.common.exception.BusinessConflictException;
import loan.backend.common.exception.ResourceNotFoundException;
import loan.backend.product.dto.CreateProductRequest;
import loan.backend.product.dto.PreviewRequest;
import loan.backend.product.dto.PreviewResponse;
import loan.backend.product.dto.ProductResponse;
import loan.backend.product.dto.UpdateProductRequest;
import loan.backend.product.schedule.Installment;
import loan.backend.product.schedule.ScheduleCalculators;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductService {

    private final LoanProductRepository productRepository;
    private final ProductMapper productMapper;
    private final ScheduleCalculators scheduleCalculators;

    @Transactional(readOnly = true)
    public Page<ProductResponse> search(String name, String code, ProductStatus status,
                                        InterestMethod method, InstallmentFrequency frequency,
                                        Pageable pageable) {
        return productRepository
                .findAll(ProductSpecifications.search(name, code, status, method, frequency), pageable)
                .map(productMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return productMapper.toResponse(getOrThrow(id));
    }

    public ProductResponse create(CreateProductRequest req) {
        if (productRepository.existsByCode(req.code())) {
            throw new BusinessConflictException("Product code already in use: " + req.code());
        }
        LoanProduct product = productMapper.toEntity(req);
        product.setAllowedTenures(new HashSet<>(req.allowedTenures()));
        validateRules(product);
        return productMapper.toResponse(productRepository.save(product));
    }

    public ProductResponse update(Long id, UpdateProductRequest req) {
        LoanProduct product = getOrThrow(id);
        productMapper.updateEntity(req, product);
        if (req.allowedTenures() != null) {
            product.getAllowedTenures().clear();
            product.getAllowedTenures().addAll(req.allowedTenures());
        }
        validateRules(product);   // checks the merged values; the transaction rolls back on failure
        return productMapper.toResponse(product);
    }

    /** Activate or retire a product (FR-PRD-03). */
    public ProductResponse changeStatus(Long id, ProductStatus status) {
        LoanProduct product = getOrThrow(id);
        product.setStatus(status);
        return productMapper.toResponse(product);
    }

    /** Sample schedule for a product (FR-RP-01). Nothing is saved. */
    @Transactional(readOnly = true)
    public PreviewResponse preview(Long id, PreviewRequest req) {
        LoanProduct product = getOrThrow(id);
        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new BusinessConflictException("Loan product is retired: " + product.getCode());
        }
        validateTerms(product, req.amount(), req.tenure());

        LocalDate start = req.startDate() != null ? req.startDate() : LocalDate.now();
        List<Installment> rows = scheduleCalculators.forMethod(product.getInterestMethod())
                .schedule(req.amount(), product.getRatePa(), req.tenure(), product.getFrequency(), start);

        BigDecimal totalInterest = rows.stream().map(Installment::interest)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        BigDecimal totalPayable = rows.stream().map(Installment::total)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        BigDecimal fee = req.amount().multiply(product.getProcessingFeePct())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        return new PreviewResponse(product.getId(), product.getCode(), req.amount(),
                product.getRatePa(), product.getInterestMethod(), product.getFrequency(),
                req.tenure(), start, fee, totalInterest, totalPayable, rows);
    }

    /** Amount and tenure must fit the product. Loan applications (stage 5) reuse this. */
    public void validateTerms(LoanProduct product, BigDecimal amount, int tenure) {
        if (amount.compareTo(product.getMinAmount()) < 0 || amount.compareTo(product.getMaxAmount()) > 0) {
            throw new BadRequestException("amount must be between "
                    + product.getMinAmount() + " and " + product.getMaxAmount());
        }
        if (!product.getAllowedTenures().contains(tenure)) {
            throw new BadRequestException("tenure must be one of "
                    + product.getAllowedTenures().stream().sorted().toList());
        }
    }

    /** Used by other services (loans, preview) that need a product entity. */
    @Transactional(readOnly = true)
    public LoanProduct getOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan product not found: " + id));
    }

    /** Rules that depend on more than one field. */
    private void validateRules(LoanProduct p) {
        if (p.getMaxAmount().compareTo(p.getMinAmount()) < 0) {
            throw new BadRequestException("maxAmount must be greater than or equal to minAmount");
        }
        if (p.getMinAge() != null && p.getMaxAge() != null && p.getMaxAge() < p.getMinAge()) {
            throw new BadRequestException("maxAge must be greater than or equal to minAge");
        }
    }
}
