package loan.backend.loan;

import loan.backend.branch.Branch;
import loan.backend.branch.BranchRepository;
import loan.backend.common.exception.BusinessConflictException;
import loan.backend.loan.dto.*;
import loan.backend.member.Gender;
import loan.backend.member.Member;
import loan.backend.member.MemberRepository;
import loan.backend.product.ProductService;
import loan.backend.product.ProductStatus;
import loan.backend.product.dto.ProductResponse;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** member -> application -> submit -> approve -> disburse -> schedule rows exist (Step 5.7). */
// src/test/resources/application.properties switches the database off for the plain tests.
// This test needs a real Postgres (Testcontainers) with Flyway, so it turns those back on.
@SpringBootTest(properties = {
        "spring.autoconfigure.exclude="
                + "org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration,"
                + "org.springframework.boot.data.redis.autoconfigure.DataRedisRepositoriesAutoConfiguration,org.springframework.boot.mongodb.autoconfigure.MongoAutoConfiguration,org.springframework.boot.data.mongodb.autoconfigure.DataMongoAutoConfiguration,org.springframework.boot.data.mongodb.autoconfigure.DataMongoRepositoriesAutoConfiguration,org.springframework.boot.mongodb.autoconfigure.health.MongoHealthContributorAutoConfiguration",
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "app.jwt.secret=dGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtMTIzNDU2",
        "app.jwt.expiration-ms=900000",
        "app.jwt.refresh-expiration-ms=86400000",
        "app.security.lockout.max-attempts=5",
        "app.security.lockout.duration-minutes=15"
})
@Testcontainers
class LoanLifecycleIT {

    @Container
    static final PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17-alpine")
                    .withDatabaseName("plst_test")
                    .withUsername("test")
                    .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    /** Login throttling needs Redis; loans do not, so the test uses a stand-in. */
    @MockitoBean StringRedisTemplate redis;

    @Autowired LoanService loanService;
    @Autowired MemberRepository memberRepository;
    @Autowired BranchRepository branchRepository;
    @Autowired ProductService productService;

    private Member newMember(String nid) {
        Branch branch = branchRepository.findAll().stream()
                .filter(b -> "BR-DHK-01".equals(b.getCode())).findFirst().orElseThrow();
        Member m = new Member();
        m.setMemberNo("MEM-T" + nid);
        m.setBranch(branch);
        m.setNameEn("Test Member");
        m.setDob(LocalDate.of(1990, 1, 1));
        m.setGender(Gender.FEMALE);
        m.setNid(nid);
        m.setPhone("01711111111");
        return memberRepository.save(m);
    }

    /** First demo product that suits a 12,000 loan over its first allowed tenure. */
    private ProductResponse product() {
        return productService.search(null, null, ProductStatus.ACTIVE, null, null, Pageable.unpaged())
                .getContent().stream()
                .filter(p -> p.minAmount().compareTo(new BigDecimal("12000")) <= 0
                        && p.maxAmount().compareTo(new BigDecimal("12000")) >= 0)
                .findFirst().orElseThrow();
    }

    private CreateLoanRequest request(Member m, ProductResponse p) {
        int tenure = p.allowedTenures().stream().sorted().findFirst().orElseThrow();
        return new CreateLoanRequest(m.getId(), p.id(), new BigDecimal("12000.00"), tenure,
                "Buy a cow", "Guarantor One", "01722222222", "Brother");
    }

    @Test
    void fullLifecycleCreatesScheduleRows() {
        Member member = newMember("1000000001");
        ProductResponse product = product();

        LoanResponse draft = loanService.create(request(member, product), "officer_rina");
        assertThat(draft.status()).isEqualTo(LoanStatus.DRAFT);
        assertThat(draft.loanNo()).matches("PO-DEMO-BR-DHK-01-\\d{4}-\\d{6}");

        loanService.submit(draft.id(), "officer_rina");
        LoanResponse approved = loanService.approve(draft.id(), null, "po_manager");
        assertThat(approved.status()).isEqualTo(LoanStatus.APPROVED);
        assertThat(approved.approvedAmount()).isEqualByComparingTo("12000.00");

        LoanResponse disbursed = loanService.disburse(draft.id(),
                new DisburseRequest(DisbursementMethod.CASH, "REF-1", LocalDate.of(2026, 1, 15)), "po_manager");
        assertThat(disbursed.status()).isEqualTo(LoanStatus.DISBURSED);

        List<LoanScheduleResponse> rows = loanService.schedule(draft.id());
        assertThat(rows).hasSize(draft.tenure());
        assertThat(rows.stream().map(LoanScheduleResponse::principal).reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo("12000.00");
        assertThat(rows.get(rows.size() - 1).outstanding()).isEqualByComparingTo("0.00");
        assertThat(disbursed.totalPayable()).isGreaterThanOrEqualTo(new BigDecimal("12000.00"));

        assertThat(loanService.history(draft.id()))
                .extracting(LoanEventResponse::toStatus)
                .containsExactly(LoanStatus.DRAFT, LoanStatus.SUBMITTED, LoanStatus.APPROVED, LoanStatus.DISBURSED);
    }

    @Test
    void approverMustDifferFromCreator() {
        Member member = newMember("1000000002");
        LoanResponse loan = loanService.create(request(member, product()), "pksf_admin");
        loanService.submit(loan.id(), "pksf_admin");

        assertThatThrownBy(() -> loanService.approve(loan.id(), null, "pksf_admin"))
                .isInstanceOf(BusinessConflictException.class)
                .hasMessageContaining("different person");
    }

    @Test
    void cannotDisburseBeforeApproval() {
        Member member = newMember("1000000003");
        LoanResponse loan = loanService.create(request(member, product()), "officer_rina");
        loanService.submit(loan.id(), "officer_rina");

        assertThatThrownBy(() -> loanService.disburse(loan.id(),
                new DisburseRequest(DisbursementMethod.BANK, null, null), "po_manager"))
                .isInstanceOf(BusinessConflictException.class);
        assertThat(loanService.schedule(loan.id())).isEmpty();
    }

    @Test
    void returnedLoanCanBeEditedAndResubmitted() {
        Member member = newMember("1000000004");
        ProductResponse product = product();
        LoanResponse loan = loanService.create(request(member, product), "officer_rina");
        loanService.submit(loan.id(), "officer_rina");
        loanService.returnForCorrection(loan.id(), new DecisionRequest("Guarantor phone missing"), "po_manager");

        loanService.update(loan.id(), new UpdateLoanRequest(new BigDecimal("12000.00"), loan.tenure(),
                "Buy a cow", "Guarantor One", "01733333333", "Brother"));
        assertThat(loanService.submit(loan.id(), "officer_rina").status()).isEqualTo(LoanStatus.SUBMITTED);
    }

    @Test
    void rejectedLoanIsFinal() {
        Member member = newMember("1000000005");
        LoanResponse loan = loanService.create(request(member, product()), "officer_rina");
        loanService.submit(loan.id(), "officer_rina");
        loanService.reject(loan.id(), new DecisionRequest("Not eligible"), "po_manager");

        assertThatThrownBy(() -> loanService.submit(loan.id(), "officer_rina"))
                .isInstanceOf(BusinessConflictException.class);
    }
}
