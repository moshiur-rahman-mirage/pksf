package loan.backend.product.schedule;

import loan.backend.product.InstallmentFrequency;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Rounding rules (4.5), checked on BOTH calculators:
 * BigDecimal, scale 2, HALF_UP, and the last installment absorbs the residue.
 */
class ScheduleRoundingTest {

    private static final LocalDate START = LocalDate.of(2025, 1, 1);
    private static final InstallmentFrequency MONTHLY = InstallmentFrequency.MONTHLY;

    static Stream<ScheduleCalculator> calculators() {
        return Stream.of(new FlatCalculator(), new DecliningCalculator());
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    @ParameterizedTest
    @MethodSource("calculators")
    void everyMoneyValueHasTwoDecimals(ScheduleCalculator calculator) {
        List<Installment> rows = calculator.schedule(bd("10000.5"), bd("13.37"), 7, MONTHLY, START);

        for (Installment r : rows) {
            assertThat(r.principal().scale()).isEqualTo(2);
            assertThat(r.interest().scale()).isEqualTo(2);
            assertThat(r.total().scale()).isEqualTo(2);
            assertThat(r.outstanding().scale()).isEqualTo(2);
        }
    }

    @ParameterizedTest
    @MethodSource("calculators")
    void principalIsRoundedHalfUpNotHalfEven(ScheduleCalculator calculator) {
        // 100.10 / 4 = 25.025 exactly. HALF_UP gives 25.03 (HALF_EVEN would give 25.02).
        // 3 x 25.03 = 75.09, so the last installment takes 100.10 - 75.09 = 25.01.
        List<Installment> rows = calculator.schedule(bd("100.10"), BigDecimal.ZERO, 4, MONTHLY, START);

        assertThat(rows.get(0).principal()).isEqualTo(bd("25.03"));
        assertThat(rows.get(2).principal()).isEqualTo(bd("25.03"));
        assertThat(rows.get(3).principal()).isEqualTo(bd("25.01"));
        assertThat(sumPrincipal(rows)).isEqualTo(bd("100.10"));
    }

    @ParameterizedTest
    @MethodSource("calculators")
    void interestIsRoundedHalfUp(ScheduleCalculator calculator) {
        // 10.00 at 0.6% for one month = 10 x 0.006 / 12 = 0.005 exactly -> 0.01
        List<Installment> rows = calculator.schedule(bd("10"), bd("0.6"), 1, MONTHLY, START);

        assertThat(rows.get(0).interest()).isEqualTo(bd("0.01"));
        assertThat(rows.get(0).total()).isEqualTo(bd("10.01"));
    }

    @ParameterizedTest
    @MethodSource("calculators")
    void amountWithMoreThanTwoDecimalsIsRoundedFirst(ScheduleCalculator calculator) {
        // 1000.005 -> 1000.01
        List<Installment> rows = calculator.schedule(bd("1000.005"), bd("12"), 6, MONTHLY, START);

        assertThat(sumPrincipal(rows)).isEqualTo(bd("1000.01"));
        assertThat(rows.get(5).outstanding()).isEqualTo(bd("0.00"));
    }

    @ParameterizedTest
    @MethodSource("calculators")
    void lastInstallmentAbsorbsResidue(ScheduleCalculator calculator) {
        // 10,000 / 7 does not divide evenly; the exact sum still has to come out
        List<Installment> rows = calculator.schedule(bd("10000"), bd("12"), 7, MONTHLY, START);

        assertThat(rows.get(6).outstanding()).isEqualTo(bd("0.00"));
        assertThat(sumPrincipal(rows)).isEqualTo(bd("10000.00"));
    }

    @ParameterizedTest
    @MethodSource("calculators")
    void tinyAmountNeverGoesNegative(ScheduleCalculator calculator) {
        // 0.01 over 12 installments: the first rows round to 0.00, the last takes the 0.01
        List<Installment> rows = calculator.schedule(bd("0.01"), bd("12"), 12, MONTHLY, START);

        assertThat(rows).hasSize(12);
        assertThat(rows).allSatisfy(r -> {
            assertThat(r.principal().signum()).isGreaterThanOrEqualTo(0);
            assertThat(r.interest().signum()).isGreaterThanOrEqualTo(0);
            assertThat(r.outstanding().signum()).isGreaterThanOrEqualTo(0);
        });
        assertThat(sumPrincipal(rows)).isEqualTo(bd("0.01"));
    }

    @ParameterizedTest
    @MethodSource("calculators")
    void largestAmountAndLongestTenureStayExact(ScheduleCalculator calculator) {
        // loan_product amounts are NUMERIC(15,2): up to 9,999,999,999,999.99
        BigDecimal huge = bd("9999999999999.99");
        List<Installment> rows = calculator.schedule(huge, bd("24"), 360, MONTHLY, START);

        assertThat(rows).hasSize(360);
        assertThat(sumPrincipal(rows)).isEqualTo(huge);
        assertThat(rows.get(359).outstanding()).isEqualTo(bd("0.00"));
    }

    @ParameterizedTest
    @MethodSource("calculators")
    void outstandingNeverIncreasesAndEndsAtZero(ScheduleCalculator calculator) {
        List<Installment> rows = calculator.schedule(bd("33333.33"), bd("17.5"), 18, MONTHLY, START);

        BigDecimal previous = bd("33333.33");
        for (Installment r : rows) {
            assertThat(r.outstanding()).isLessThanOrEqualTo(previous);
            previous = r.outstanding();
        }
        assertThat(previous).isEqualTo(bd("0.00"));
    }

    private static BigDecimal sumPrincipal(List<Installment> rows) {
        return rows.stream().map(Installment::principal).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }
}
