package loan.backend.repayment;

import loan.backend.repayment.RepaymentAllocator.Due;
import loan.backend.repayment.RepaymentAllocator.Part;
import loan.backend.repayment.RepaymentAllocator.Result;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RepaymentAllocatorTest {

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    private static Due due(int no, String fee, String interest, String principal) {
        return new Due(no, d(fee), d(interest), d(principal));
    }

    /** Three installments of 2,000 principal + 120 interest, as in a 6,000 loan. */
    private final List<Due> dues = List.of(
            due(1, "0.00", "120.00", "2000.00"),
            due(2, "0.00", "120.00", "2000.00"),
            due(3, "0.00", "120.00", "2000.00"));

    @Test
    void partialPaymentPaysInterestBeforePrincipal() {
        Result r = RepaymentAllocator.allocate(dues, d("1000.00"));

        assertThat(r.parts()).hasSize(1);
        Part p = r.parts().get(0);
        assertThat(p.installmentNo()).isEqualTo(1);
        assertThat(p.interest()).isEqualByComparingTo("120.00");
        assertThat(p.principal()).isEqualByComparingTo("880.00");
        assertThat(r.leftover()).isEqualByComparingTo("0.00");
    }

    @Test
    void exactPaymentOfOneInstallmentClearsOnlyThatInstallment() {
        Result r = RepaymentAllocator.allocate(dues, d("2120.00"));

        assertThat(r.parts()).hasSize(1);
        assertThat(r.parts().get(0).total()).isEqualByComparingTo("2120.00");
        assertThat(r.leftover()).isEqualByComparingTo("0.00");
    }

    @Test
    void advancePaymentMovesOnToLaterInstallments() {
        Result r = RepaymentAllocator.allocate(dues, d("5000.00"));

        assertThat(r.parts()).extracting(Part::installmentNo).containsExactly(1, 2, 3);
        assertThat(r.parts().get(0).total()).isEqualByComparingTo("2120.00");
        assertThat(r.parts().get(1).total()).isEqualByComparingTo("2120.00");
        assertThat(r.parts().get(2).interest()).isEqualByComparingTo("120.00");
        assertThat(r.parts().get(2).principal()).isEqualByComparingTo("640.00");
        assertThat(r.leftover()).isEqualByComparingTo("0.00");
    }

    @Test
    void lateFeeIsPaidFirstInsideAnInstallment() {
        List<Due> withFee = List.of(due(1, "42.40", "120.00", "2000.00"));

        Result r = RepaymentAllocator.allocate(withFee, d("100.00"));

        Part p = r.parts().get(0);
        assertThat(p.fee()).isEqualByComparingTo("42.40");
        assertThat(p.interest()).isEqualByComparingTo("57.60");
        assertThat(p.principal()).isEqualByComparingTo("0.00");
    }

    @Test
    void amountAboveTheWholeBalanceLeavesALeftover() {
        Result r = RepaymentAllocator.allocate(dues, d("7000.00"));

        BigDecimal allocated = r.parts().stream().map(Part::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(allocated).isEqualByComparingTo("6360.00");
        assertThat(r.leftover()).isEqualByComparingTo("640.00");
    }

    @Test
    void partsAlwaysAddUpToTheAmountMinusLeftover() {
        for (String amount : List.of("0.01", "119.99", "120.00", "2119.99", "2120.01", "6359.99", "6360.00")) {
            Result r = RepaymentAllocator.allocate(dues, d(amount));
            BigDecimal sum = r.parts().stream().map(Part::total).reduce(BigDecimal.ZERO, BigDecimal::add);
            assertThat(sum.add(r.leftover())).as(amount).isEqualByComparingTo(amount);
        }
    }

    @Test
    void installmentsWithNothingLeftAreSkipped() {
        List<Due> mixed = List.of(
                due(1, "0.00", "0.00", "0.00"),
                due(2, "0.00", "120.00", "2000.00"));

        Result r = RepaymentAllocator.allocate(mixed, d("500.00"));

        assertThat(r.parts()).extracting(Part::installmentNo).containsExactly(2);
    }
}
