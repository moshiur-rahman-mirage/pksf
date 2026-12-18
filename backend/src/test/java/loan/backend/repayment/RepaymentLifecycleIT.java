package loan.backend.repayment;

import loan.backend.branch.Branch;
import loan.backend.branch.BranchRepository;
import loan.backend.common.exception.BadRequestException;
import loan.backend.common.exception.BusinessConflictException;
import loan.backend.loan.DisbursementMethod;
import loan.backend.loan.LoanScheduleRepository;
import loan.backend.loan.LoanService;
import loan.backend.loan.LoanStatus;
import loan.backend.loan.dto.CreateLoanRequest;
import loan.backend.loan.dto.DisburseRequest;
import loan.backend.loan.dto.LoanResponse;
import loan.backend.member.Gender;
import loan.backend.member.Member;
import loan.backend.member.MemberRepository;
import loan.backend.product.ProductService;
import loan.backend.product.ProductStatus;
import loan.backend.product.dto.ProductResponse;
import loan.backend.report.DashboardService;
import loan.backend.repayment.dto.RecordRepaymentRequest;
import loan.backend.repayment.dto.RepaymentResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Real Postgres and real Redis: locking, idempotency, reversal and the overdue job. */
@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.autoconfigure.exclude=org.springframework.boot.mongodb.autoconfigure.MongoAutoConfiguration,org.springframework.boot.data.mongodb.autoconfigure.DataMongoAutoConfiguration,org.springframework.boot.data.mongodb.autoconfigure.DataMongoRepositoriesAutoConfiguration,org.springframework.boot.mongodb.autoconfigure.health.MongoHealthContributorAutoConfiguration",
        "spring.jpa.hibernate.ddl-auto=validate",
        "app.jwt.secret=dGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtMTIzNDU2",
        "app.jwt.expiration-ms=900000",
        "app.jwt.refresh-expiration-ms=86400000",
        "app.security.lockout.max-attempts=5",
        "app.security.lockout.duration-minutes=15",
        "app.loan.overdue-cron=-"
})
@Testcontainers
class RepaymentLifecycleIT {

    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine")
            .withDatabaseName("plst_test").withUsername("test").withPassword("test");

    @Container
    static final GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
        registry.add("spring.data.redis.password", () -> "");
    }

    @Autowired LoanService loanService;
    @Autowired RepaymentService repaymentService;
    @Autowired OverdueService overdueService;
    @Autowired LoanScheduleRepository scheduleRepository;
    @Autowired MemberRepository memberRepository;
    @Autowired BranchRepository branchRepository;
    @Autowired ProductService productService;
    @Autowired DashboardService dashboardService;

    private int nidCounter = 0;

    private Member newMember() {
        Branch branch = branchRepository.findAll().stream()
                .filter(b -> "BR-DHK-01".equals(b.getCode())).findFirst().orElseThrow();
        String nid = String.format("30000%05d", ++nidCounter + (int) (System.nanoTime() % 90000));
        Member m = new Member();
        m.setMemberNo("MEM-R" + nid);
        m.setBranch(branch);
        m.setNameEn("Repayment Tester");
        m.setDob(LocalDate.of(1990, 1, 1));
        m.setGender(Gender.FEMALE);
        m.setNid(nid);
        m.setPhone("01711111111");
        return memberRepository.save(m);
    }

    /** A DISBURSED loan of 12,000 on the first suitable product. */
    private LoanResponse disbursedLoan(LocalDate disbursedOn) {
        ProductResponse product = productService.search(null, null, ProductStatus.ACTIVE, null, null, Pageable.unpaged())
                .getContent().stream()
                .filter(p -> p.minAmount().compareTo(new BigDecimal("12000")) <= 0
                        && p.maxAmount().compareTo(new BigDecimal("12000")) >= 0)
                .findFirst().orElseThrow();
        int tenure = product.allowedTenures().stream().sorted().findFirst().orElseThrow();
        Member member = newMember();

        LoanResponse loan = loanService.create(new CreateLoanRequest(member.getId(), product.id(),
                new BigDecimal("12000.00"), tenure, "Test", "Guarantor", "01722222222", null), "officer_rina");
        loanService.submit(loan.id(), "officer_rina");
        loanService.approve(loan.id(), null, "po_manager");
        return loanService.disburse(loan.id(), new DisburseRequest(DisbursementMethod.CASH, null, disbursedOn), "po_manager");
    }

    private RecordRepaymentRequest pay(String amount) {
        return new RecordRepaymentRequest(new BigDecimal(amount), PaymentMethod.CASH, null, null);
    }

    private BigDecimal outstanding(Long loanId) {
        return loanService.findById(loanId).outstandingAmount();
    }

    @Test
    void paymentsReduceTheBalanceAndTheLoanClosesWhenPaidInFull() {
        LoanResponse loan = disbursedLoan(LocalDate.now());
        BigDecimal total = loan.totalPayable();
        assertThat(loan.outstandingAmount()).isEqualByComparingTo(total);

        RepaymentResponse first = repaymentService.record(loan.id(), pay("1000.00"), "officer_rina", null);
        assertThat(first.receiptNo()).startsWith("RCP-");
        assertThat(first.allocations()).isNotEmpty();
        assertThat(outstanding(loan.id())).isEqualByComparingTo(total.subtract(new BigDecimal("1000.00")));
        assertThat(loanService.findById(loan.id()).status()).isEqualTo(LoanStatus.DISBURSED);

        repaymentService.record(loan.id(), new RecordRepaymentRequest(
                total.subtract(new BigDecimal("1000.00")), PaymentMethod.BANK, "TRX-1", null), "officer_rina", null);

        LoanResponse closed = loanService.findById(loan.id());
        assertThat(closed.status()).isEqualTo(LoanStatus.CLOSED);
        assertThat(closed.outstandingAmount()).isEqualByComparingTo("0.00");
        assertThat(scheduleRepository.findByLoanIdOrderByInstallmentNo(loan.id()))
                .allMatch(s -> "PAID".equals(s.getStatus()));
    }

    @Test
    void dashboardCacheIsClearedAfterDisbursementRepaymentAndReversal() {
        BigDecimal before = dashboardService.dashboard(null).outstanding();
        assertThat(dashboardService.dashboard(null).outstanding()).isEqualByComparingTo(before);   // second call: from cache

        LoanResponse loan = disbursedLoan(LocalDate.now());
        BigDecimal afterDisburse = dashboardService.dashboard(null).outstanding();
        assertThat(afterDisburse).isEqualByComparingTo(before.add(loan.totalPayable()));

        RepaymentResponse payment = repaymentService.record(loan.id(), pay("700.00"), "officer_rina", null);
        BigDecimal afterPayment = dashboardService.dashboard(null).outstanding();
        assertThat(afterPayment).isEqualByComparingTo(afterDisburse.subtract(new BigDecimal("700.00")));

        repaymentService.reverse(payment.id(), "entered by mistake", "po_manager");
        assertThat(dashboardService.dashboard(null).outstanding()).isEqualByComparingTo(afterDisburse);
    }

    @Test
    void paymentAboveTheOutstandingBalanceIsRejected() {
        LoanResponse loan = disbursedLoan(LocalDate.now());
        BigDecimal tooMuch = loan.totalPayable().add(new BigDecimal("0.01"));

        assertThatThrownBy(() -> repaymentService.record(loan.id(),
                new RecordRepaymentRequest(tooMuch, PaymentMethod.CASH, null, null), "officer_rina", null))
                .isInstanceOf(BadRequestException.class);
        assertThat(outstanding(loan.id())).isEqualByComparingTo(loan.totalPayable());
    }

    @Test
    void sameIdempotencyKeyRecordsOnePayment() {
        LoanResponse loan = disbursedLoan(LocalDate.now());
        String key = "key-" + System.nanoTime();

        RepaymentResponse a = repaymentService.record(loan.id(), pay("500.00"), "officer_rina", key);
        RepaymentResponse b = repaymentService.record(loan.id(), pay("500.00"), "officer_rina", key);

        assertThat(b.id()).isEqualTo(a.id());
        assertThat(repaymentService.history(loan.id())).hasSize(1);
        assertThat(outstanding(loan.id())).isEqualByComparingTo(loan.totalPayable().subtract(new BigDecimal("500.00")));
    }

    @Test
    void twentyParallelPaymentsLeaveTheBalanceCorrect() throws Exception {
        LoanResponse loan = disbursedLoan(LocalDate.now());
        ExecutorService pool = Executors.newFixedThreadPool(20);
        try {
            List<Callable<RepaymentResponse>> jobs = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                jobs.add(() -> repaymentService.record(loan.id(), pay("100.00"), "officer_rina", null));
            }
            for (Future<RepaymentResponse> f : pool.invokeAll(jobs)) {
                f.get();   // rethrows if any payment failed
            }
        } finally {
            pool.shutdown();
        }

        assertThat(repaymentService.history(loan.id())).hasSize(20);
        assertThat(outstanding(loan.id())).isEqualByComparingTo(loan.totalPayable().subtract(new BigDecimal("2000.00")));
        BigDecimal paid = scheduleRepository.findByLoanIdOrderByInstallmentNo(loan.id()).stream()
                .map(s -> s.getPaidAmount()).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(paid).isEqualByComparingTo("2000.00");
    }

    @Test
    void reversalRestoresTheBalanceAndCanOnlyHappenOnce() {
        LoanResponse loan = disbursedLoan(LocalDate.now());
        RepaymentResponse payment = repaymentService.record(loan.id(), pay("2500.00"), "officer_rina", null);

        RepaymentResponse reversal = repaymentService.reverse(payment.id(), "Wrong member", "po_manager");

        assertThat(reversal.type()).isEqualTo(RepaymentType.REVERSAL);
        assertThat(reversal.reversesId()).isEqualTo(payment.id());
        assertThat(outstanding(loan.id())).isEqualByComparingTo(loan.totalPayable());
        assertThat(scheduleRepository.findByLoanIdOrderByInstallmentNo(loan.id()))
                .allMatch(s -> s.getPaidAmount().signum() == 0);
        assertThat(repaymentService.history(loan.id()))
                .filteredOn(r -> r.id().equals(payment.id())).singleElement()
                .satisfies(r -> assertThat(r.reversed()).isTrue());

        assertThatThrownBy(() -> repaymentService.reverse(payment.id(), "Again", "po_manager"))
                .isInstanceOf(BusinessConflictException.class);
        assertThatThrownBy(() -> repaymentService.reverse(reversal.id(), "Reverse a reversal", "po_manager"))
                .isInstanceOf(BusinessConflictException.class);
    }

    @Test
    void overdueJobMarksInstallmentsAndChargesTheLateFeeOnce() {
        LoanResponse loan = disbursedLoan(LocalDate.now().minusMonths(3));   // first installment is long overdue
        BigDecimal before = outstanding(loan.id());

        int marked = overdueService.markOverdue(loan.id(), LocalDate.now());
        BigDecimal afterFirstRun = outstanding(loan.id());

        assertThat(marked).isGreaterThan(0);
        assertThat(scheduleRepository.findByLoanIdOrderByInstallmentNo(loan.id()).get(0).getStatus()).isEqualTo("OVERDUE");
        assertThat(afterFirstRun).isGreaterThan(before);   // the demo products charge a late fee

        assertThat(overdueService.markOverdue(loan.id(), LocalDate.now())).isZero();
        assertThat(outstanding(loan.id())).isEqualByComparingTo(afterFirstRun);
        assertThat(overdueService.loansToCheck(LocalDate.now())).doesNotContain(loan.id());
    }
}
