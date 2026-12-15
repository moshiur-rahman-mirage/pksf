package loan.backend.product.schedule;

import loan.backend.product.InstallmentFrequency;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DecliningCalculatorTest {

    private final DecliningCalculator calculator = new DecliningCalculator();

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    @Test
    void twelveThousandAtTwelvePercentOverTwelveMonths() {
        // Hand calculation: i = 12% / 12 = 0.01
        // (1.01)^12 = 1.12682503...  ->  EMI = 12,000 x 0.01 x 1.12682503 / 0.12682503 = 1,066.19
        // Row 1: interest = 12,000.00 x 0.01 = 120.00,     principal = 1,066.19 - 120.00 = 946.19, left 11,053.81
        // Row 2: interest = 11,053.81 x 0.01 = 110.5381 -> 110.54, principal = 955.65,             left 10,098.16
        List<Installment> rows = calculator.schedule(bd("12000"), bd("12"), 12,
                InstallmentFrequency.MONTHLY, LocalDate.of(2025, 1, 15));

        assertThat(rows).hasSize(12);

        assertThat(rows.get(0).interest()).isEqualTo(bd("120.00"));
        assertThat(rows.get(0).principal()).isEqualTo(bd("946.19"));
        assertThat(rows.get(0).total()).isEqualTo(bd("1066.19"));
        assertThat(rows.get(0).outstanding()).isEqualTo(bd("11053.81"));

        assertThat(rows.get(1).interest()).isEqualTo(bd("110.54"));
        assertThat(rows.get(1).principal()).isEqualTo(bd("955.65"));
        assertThat(rows.get(1).outstanding()).isEqualTo(bd("10098.16"));

        assertThat(rows.get(0).dueDate()).isEqualTo(LocalDate.of(2025, 2, 15));
        assertThat(rows.get(11).dueDate()).isEqualTo(LocalDate.of(2026, 1, 15));
    }

    @Test
    void sumOfPrincipalEqualsLoanAmountExactly() {
        List<Installment> rows = calculator.schedule(bd("12000"), bd("12"), 12,
                InstallmentFrequency.MONTHLY, LocalDate.of(2025, 1, 15));

        assertThat(sum(rows, false)).isEqualTo(bd("12000.00"));
        assertThat(rows.get(11).outstanding()).isEqualTo(bd("0.00"));
    }

    @Test
    void lastInstallmentIsWithinAFewCentsOfTheEmi() {
        List<Installment> rows = calculator.schedule(bd("12000"), bd("12"), 12,
                InstallmentFrequency.MONTHLY, LocalDate.of(2025, 1, 15));

        BigDecimal emi = rows.get(0).total();
        BigDecimal gap = rows.get(11).total().subtract(emi).abs();
        assertThat(gap).isLessThan(bd("0.20"));
    }

    @Test
    void interestFallsAsPrincipalIsRepaid() {
        List<Installment> rows = calculator.schedule(bd("50000"), bd("18"), 24,
                InstallmentFrequency.MONTHLY, LocalDate.of(2025, 1, 1));

        for (int i = 1; i < rows.size(); i++) {
            assertThat(rows.get(i).interest()).isLessThan(rows.get(i - 1).interest());
            assertThat(rows.get(i).principal().subtract(rows.get(i - 1).principal()).signum())
                    .as("principal part grows (allowing the last-row residue)")
                    .isGreaterThanOrEqualTo(i == rows.size() - 1 ? -1 : 0);
        }
    }

    @Test
    void costsLessInterestThanFlatForTheSameLoan() {
        List<Installment> declining = calculator.schedule(bd("12000"), bd("12"), 12,
                InstallmentFrequency.MONTHLY, LocalDate.of(2025, 1, 1));
        List<Installment> flat = new FlatCalculator().schedule(bd("12000"), bd("12"), 12,
                InstallmentFrequency.MONTHLY, LocalDate.of(2025, 1, 1));

        assertThat(sum(declining, true)).isLessThan(sum(flat, true));
    }

    @Test
    void weeklySchedule() {
        // i = 10% / 52 per week
        List<Installment> rows = calculator.schedule(bd("5200"), bd("10"), 52,
                InstallmentFrequency.WEEKLY, LocalDate.of(2025, 1, 6));

        assertThat(rows).hasSize(52);
        // First week interest = 5,200 x 0.10 / 52 = 10.00
        assertThat(rows.get(0).interest()).isEqualTo(bd("10.00"));
        assertThat(rows.get(0).dueDate()).isEqualTo(LocalDate.of(2025, 1, 13));
        assertThat(sum(rows, false)).isEqualTo(bd("5200.00"));
        assertThat(rows.get(51).outstanding()).isEqualTo(bd("0.00"));
    }

    @Test
    void zeroRateSplitsPrincipalEvenlyWithNoInterest() {
        List<Installment> rows = calculator.schedule(bd("1200"), BigDecimal.ZERO, 12,
                InstallmentFrequency.MONTHLY, LocalDate.of(2025, 1, 1));

        assertThat(rows).allSatisfy(r -> {
            assertThat(r.interest()).isEqualTo(bd("0.00"));
            assertThat(r.principal()).isEqualTo(bd("100.00"));
        });
        assertThat(rows.get(11).outstanding()).isEqualTo(bd("0.00"));
    }

    @Test
    void zeroRateResidueGoesToTheLastInstallment() {
        // 100 / 3 = 33.33, 33.33, 33.34
        List<Installment> rows = calculator.schedule(bd("100"), BigDecimal.ZERO, 3,
                InstallmentFrequency.MONTHLY, LocalDate.of(2025, 1, 1));

        assertThat(rows.get(0).principal()).isEqualTo(bd("33.33"));
        assertThat(rows.get(2).principal()).isEqualTo(bd("33.34"));
        assertThat(sum(rows, false)).isEqualTo(bd("100.00"));
    }

    @Test
    void singleInstallmentRepaysPrincipalPlusOnePeriodOfInterest() {
        List<Installment> rows = calculator.schedule(bd("1000"), bd("12"), 1,
                InstallmentFrequency.MONTHLY, LocalDate.of(2025, 1, 1));

        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).principal()).isEqualTo(bd("1000.00"));
        assertThat(rows.get(0).interest()).isEqualTo(bd("10.00"));
        assertThat(rows.get(0).total()).isEqualTo(bd("1010.00"));
        assertThat(rows.get(0).outstanding()).isEqualTo(bd("0.00"));
    }

    @Test
    void longTenureKeepsPrecision() {
        List<Installment> rows = calculator.schedule(bd("250000"), bd("24"), 360,
                InstallmentFrequency.MONTHLY, LocalDate.of(2025, 1, 1));

        assertThat(rows).hasSize(360);
        assertThat(sum(rows, false)).isEqualTo(bd("250000.00"));
        assertThat(rows.get(359).outstanding()).isEqualTo(bd("0.00"));
    }

    @Test
    void principalAlwaysSumsToLoanAmountAndEveryRowAddsUp() {
        BigDecimal[] principals = {bd("1"), bd("999.99"), bd("10000"), bd("12345.67"), bd("100000")};
        BigDecimal[] rates = {bd("0"), bd("7.5"), bd("12"), bd("24.99")};
        int[] tenures = {1, 2, 3, 6, 7, 11, 12, 24, 36, 52};

        for (BigDecimal p : principals) {
            for (BigDecimal r : rates) {
                for (int n : tenures) {
                    for (InstallmentFrequency f : InstallmentFrequency.values()) {
                        List<Installment> rows = calculator.schedule(p, r, n, f, LocalDate.of(2025, 1, 31));

                        String label = p + " @ " + r + "% x " + n + " " + f;
                        assertThat(rows).as(label).hasSize(n);
                        assertThat(sum(rows, false)).as(label).isEqualTo(p.setScale(2));
                        assertThat(rows.get(n - 1).outstanding()).as(label).isEqualTo(bd("0.00"));
                        BigDecimal left = p.setScale(2);
                        for (Installment row : rows) {
                            left = left.subtract(row.principal());
                            assertThat(row.total()).as(label).isEqualTo(row.principal().add(row.interest()));
                            assertThat(row.outstanding()).as(label).isEqualTo(left);
                            assertThat(row.principal().signum()).as(label).isGreaterThanOrEqualTo(0);
                            assertThat(row.interest().signum()).as(label).isGreaterThanOrEqualTo(0);
                        }
                    }
                }
            }
        }
    }

    @Test
    void invalidInputIsRejected() {
        LocalDate start = LocalDate.of(2025, 1, 1);
        InstallmentFrequency m = InstallmentFrequency.MONTHLY;

        assertThatThrownBy(() -> calculator.schedule(bd("0"), bd("12"), 12, m, start))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> calculator.schedule(bd("1000"), bd("-1"), 12, m, start))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> calculator.schedule(bd("1000"), bd("12"), 0, m, start))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> calculator.schedule(bd("1000"), bd("12"), 12, null, start))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> calculator.schedule(bd("1000"), bd("12"), 12, m, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static BigDecimal sum(List<Installment> rows, boolean interest) {
        return rows.stream()
                .map(r -> interest ? r.interest() : r.principal())
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }
}
