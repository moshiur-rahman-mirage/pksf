package loan.backend.product.schedule;

import loan.backend.product.InstallmentFrequency;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FlatCalculatorTest {

    private final FlatCalculator calculator = new FlatCalculator();

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    @Test
    void twelveThousandAtTwelvePercentOverTwelveMonths() {
        // Hand calculation: interest = 12,000 x 12% x 1 year = 1,440
        // Each installment = (12,000 + 1,440) / 12 = 1,120 = 1,000 principal + 120 interest
        List<Installment> rows = calculator.schedule(bd("12000"), bd("12"), 12,
                InstallmentFrequency.MONTHLY, LocalDate.of(2025, 1, 15));

        assertThat(rows).hasSize(12);
        for (int i = 0; i < 12; i++) {
            Installment row = rows.get(i);
            assertThat(row.no()).isEqualTo(i + 1);
            assertThat(row.principal()).isEqualTo(bd("1000.00"));
            assertThat(row.interest()).isEqualTo(bd("120.00"));
            assertThat(row.total()).isEqualTo(bd("1120.00"));
            assertThat(row.outstanding()).isEqualTo(bd("12000.00").subtract(bd("1000.00").multiply(BigDecimal.valueOf(i + 1))));
        }
        assertThat(rows.get(0).dueDate()).isEqualTo(LocalDate.of(2025, 2, 15));
        assertThat(rows.get(11).dueDate()).isEqualTo(LocalDate.of(2026, 1, 15));
        assertThat(rows.get(11).outstanding()).isEqualTo(bd("0.00"));
        assertThat(sum(rows, true)).isEqualTo(bd("1440.00"));
    }

    @Test
    void weeklySchedule() {
        // 5,200 at 10% for 52 weeks = 1 year: interest 520, so 100 principal + 10 interest per week
        List<Installment> rows = calculator.schedule(bd("5200"), bd("10"), 52,
                InstallmentFrequency.WEEKLY, LocalDate.of(2025, 1, 6));

        assertThat(rows).hasSize(52);
        assertThat(rows.get(0).principal()).isEqualTo(bd("100.00"));
        assertThat(rows.get(0).interest()).isEqualTo(bd("10.00"));
        assertThat(rows.get(0).dueDate()).isEqualTo(LocalDate.of(2025, 1, 13));
        assertThat(rows.get(51).dueDate()).isEqualTo(LocalDate.of(2026, 1, 5));
        assertThat(rows.get(51).outstanding()).isEqualTo(bd("0.00"));
    }

    @Test
    void shorterThanAYearChargesLessInterest() {
        // 6,000 at 12% for 6 months = half a year: interest 360, so 1,000 + 60 per month
        List<Installment> rows = calculator.schedule(bd("6000"), bd("12"), 6,
                InstallmentFrequency.MONTHLY, LocalDate.of(2025, 1, 1));

        assertThat(sum(rows, true)).isEqualTo(bd("360.00"));
        assertThat(rows.get(0).total()).isEqualTo(bd("1060.00"));
    }

    @Test
    void lastInstallmentAbsorbsRoundingResidue() {
        // 10,000 at 12% for 7 months: interest 700.00, 100.00 per month.
        // 10,000 / 7 = 1,428.571... -> 1,428.57 x 6 = 8,571.42, so the last principal is 1,428.58
        List<Installment> rows = calculator.schedule(bd("10000"), bd("12"), 7,
                InstallmentFrequency.MONTHLY, LocalDate.of(2025, 1, 1));

        assertThat(rows.get(0).principal()).isEqualTo(bd("1428.57"));
        assertThat(rows.get(5).principal()).isEqualTo(bd("1428.57"));
        assertThat(rows.get(6).principal()).isEqualTo(bd("1428.58"));
        assertThat(rows.get(6).total()).isEqualTo(bd("1528.58"));
        assertThat(rows.get(6).outstanding()).isEqualTo(bd("0.00"));
        assertThat(sum(rows, false)).isEqualTo(bd("10000.00"));
        assertThat(sum(rows, true)).isEqualTo(bd("700.00"));
    }

    @Test
    void interestResidueGoesToLastInstallmentToo() {
        // 1,000 at 10% for 3 months: interest = 25.00, 25 / 3 = 8.33 x 2 = 16.66, last = 8.34
        List<Installment> rows = calculator.schedule(bd("1000"), bd("10"), 3,
                InstallmentFrequency.MONTHLY, LocalDate.of(2025, 1, 1));

        assertThat(rows.get(0).interest()).isEqualTo(bd("8.33"));
        assertThat(rows.get(2).interest()).isEqualTo(bd("8.34"));
        assertThat(sum(rows, true)).isEqualTo(bd("25.00"));
        assertThat(sum(rows, false)).isEqualTo(bd("1000.00"));
    }

    @Test
    void zeroRateHasNoInterest() {
        List<Installment> rows = calculator.schedule(bd("1200"), BigDecimal.ZERO, 12,
                InstallmentFrequency.MONTHLY, LocalDate.of(2025, 1, 1));

        assertThat(rows).allSatisfy(r -> assertThat(r.interest()).isEqualTo(bd("0.00")));
        assertThat(rows.get(0).principal()).isEqualTo(bd("100.00"));
    }

    @Test
    void singleInstallmentTakesEverything() {
        List<Installment> rows = calculator.schedule(bd("1000"), bd("12"), 1,
                InstallmentFrequency.MONTHLY, LocalDate.of(2025, 1, 1));

        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).principal()).isEqualTo(bd("1000.00"));
        assertThat(rows.get(0).interest()).isEqualTo(bd("10.00"));   // 1,000 x 12% x 1/12
        assertThat(rows.get(0).outstanding()).isEqualTo(bd("0.00"));
    }

    @Test
    void dueDatesAreCountedFromStartDate() {
        List<Installment> rows = calculator.schedule(bd("3000"), bd("12"), 3,
                InstallmentFrequency.MONTHLY, LocalDate.of(2025, 1, 31));

        assertThat(rows.get(0).dueDate()).isEqualTo(LocalDate.of(2025, 2, 28));
        assertThat(rows.get(1).dueDate()).isEqualTo(LocalDate.of(2025, 3, 31));
        assertThat(rows.get(2).dueDate()).isEqualTo(LocalDate.of(2025, 4, 30));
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
                        for (Installment row : rows) {
                            assertThat(row.total()).as(label).isEqualTo(row.principal().add(row.interest()));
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
        assertThatThrownBy(() -> calculator.schedule(bd("-5"), bd("12"), 12, m, start))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> calculator.schedule(null, bd("12"), 12, m, start))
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
