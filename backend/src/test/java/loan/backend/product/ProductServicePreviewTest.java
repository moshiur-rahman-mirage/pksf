package loan.backend.product;

import loan.backend.common.exception.BadRequestException;
import loan.backend.common.exception.BusinessConflictException;
import loan.backend.common.exception.ResourceNotFoundException;
import loan.backend.product.dto.PreviewRequest;
import loan.backend.product.dto.PreviewResponse;
import loan.backend.product.schedule.ScheduleCalculators;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServicePreviewTest {

    @Mock
    private LoanProductRepository productRepository;
    @Mock
    private ProductMapper productMapper;

    private ProductService service;

    @BeforeEach
    void setUp() {
        service = new ProductService(productRepository, productMapper, new ScheduleCalculators());
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private LoanProduct product(InterestMethod method) {
        LoanProduct p = new LoanProduct();
        p.setCode("TEST");
        p.setName("Test product");
        p.setMinAmount(bd("5000"));
        p.setMaxAmount(bd("100000"));
        p.setRatePa(bd("12"));
        p.setInterestMethod(method);
        p.setFrequency(InstallmentFrequency.MONTHLY);
        p.setAllowedTenures(Set.of(6, 12, 24));
        p.setProcessingFeePct(bd("1"));
        when(productRepository.findById(1L)).thenReturn(Optional.of(p));
        return p;
    }

    @Test
    void flatPreviewReturnsScheduleAndTotals() {
        product(InterestMethod.FLAT);

        PreviewResponse res = service.preview(1L,
                new PreviewRequest(bd("12000"), 12, LocalDate.of(2025, 1, 15)));

        assertThat(res.installments()).hasSize(12);
        assertThat(res.installments().get(0).total()).isEqualTo(bd("1120.00"));
        assertThat(res.totalInterest()).isEqualTo(bd("1440.00"));
        assertThat(res.totalPayable()).isEqualTo(bd("13440.00"));
        assertThat(res.processingFee()).isEqualTo(bd("120.00"));   // 1% of 12,000
        assertThat(res.startDate()).isEqualTo(LocalDate.of(2025, 1, 15));
        assertThat(res.interestMethod()).isEqualTo(InterestMethod.FLAT);
    }

    @Test
    void decliningPreviewUsesTheDecliningCalculator() {
        product(InterestMethod.DECLINING);

        PreviewResponse res = service.preview(1L,
                new PreviewRequest(bd("12000"), 12, LocalDate.of(2025, 1, 15)));

        assertThat(res.installments().get(0).interest()).isEqualTo(bd("120.00"));
        assertThat(res.installments().get(0).principal()).isEqualTo(bd("946.19"));
        assertThat(res.totalInterest()).isLessThan(bd("1440.00"));
    }

    @Test
    void startDateDefaultsToToday() {
        product(InterestMethod.FLAT);

        PreviewResponse res = service.preview(1L, new PreviewRequest(bd("12000"), 12, null));

        assertThat(res.startDate()).isEqualTo(LocalDate.now());
    }

    @Test
    void amountBelowMinimumIsRejected() {
        product(InterestMethod.FLAT);

        assertThatThrownBy(() -> service.preview(1L, new PreviewRequest(bd("4999.99"), 12, null)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("amount");
    }

    @Test
    void amountAboveMaximumIsRejected() {
        product(InterestMethod.FLAT);

        assertThatThrownBy(() -> service.preview(1L, new PreviewRequest(bd("100000.01"), 12, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void amountsAtTheLimitsAreAccepted() {
        product(InterestMethod.FLAT);

        assertThat(service.preview(1L, new PreviewRequest(bd("5000"), 6, null)).installments()).hasSize(6);
        assertThat(service.preview(1L, new PreviewRequest(bd("100000"), 24, null)).installments()).hasSize(24);
    }

    @Test
    void tenureNotAllowedIsRejected() {
        product(InterestMethod.FLAT);

        assertThatThrownBy(() -> service.preview(1L, new PreviewRequest(bd("12000"), 18, null)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("tenure");
    }

    @Test
    void retiredProductIsRejected() {
        LoanProduct p = product(InterestMethod.FLAT);
        p.setStatus(ProductStatus.RETIRED);

        assertThatThrownBy(() -> service.preview(1L, new PreviewRequest(bd("12000"), 12, null)))
                .isInstanceOf(BusinessConflictException.class);
    }

    @Test
    void unknownProductIsNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.preview(99L, new PreviewRequest(bd("12000"), 12, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
