package loan.backend.audit;

import loan.backend.branch.Branch;
import loan.backend.branch.BranchRepository;
import loan.backend.loan.DisbursementMethod;
import loan.backend.loan.LoanService;
import loan.backend.loan.dto.CreateLoanRequest;
import loan.backend.loan.dto.DisburseRequest;
import loan.backend.loan.dto.LoanResponse;
import loan.backend.member.Gender;
import loan.backend.member.Member;
import loan.backend.member.MemberRepository;
import loan.backend.po.PoService;
import loan.backend.po.dto.PoResponse;
import loan.backend.po.dto.UpdatePoRequest;
import loan.backend.product.ProductService;
import loan.backend.product.ProductStatus;
import loan.backend.product.dto.ProductResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

/** Real Postgres + real MongoDB: loan state changes and PO updates leave audit entries with before/after (Stage 8). */
@SpringBootTest(properties = {
        "spring.autoconfigure.exclude="
                + "org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration,"
                + "org.springframework.boot.data.redis.autoconfigure.DataRedisRepositoriesAutoConfiguration",
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "app.jwt.secret=dGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtMTIzNDU2",
        "app.jwt.expiration-ms=900000",
        "app.jwt.refresh-expiration-ms=86400000",
        "app.security.lockout.max-attempts=5",
        "app.security.lockout.duration-minutes=15"
})
@Testcontainers
class AuditIT {

    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine")
            .withDatabaseName("plst_test").withUsername("test").withPassword("test");

    @Container
    static final GenericContainer<?> mongo = new GenericContainer<>("mongo:7").withExposedPorts(27017);

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.mongodb.uri",
                () -> "mongodb://" + mongo.getHost() + ":" + mongo.getMappedPort(27017) + "/audit_test");
    }

    @MockitoBean StringRedisTemplate redis;

    @Autowired LoanService loanService;
    @Autowired PoService poService;
    @Autowired AuditService auditService;
    @Autowired MemberRepository memberRepository;
    @Autowired BranchRepository branchRepository;
    @Autowired ProductService productService;

    @AfterEach
    void clearUser() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(String username) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, "n/a", List.of()));
    }

    /** The listener saves on another thread, so wait until the wanted number of entries is there. */
    private List<AuditLog> await(Supplier<Page<AuditLog>> query, int expected) throws InterruptedException {
        for (int i = 0; i < 100; i++) {
            Page<AuditLog> page = query.get();
            if (page.getTotalElements() >= expected) {
                return page.getContent();
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Expected " + expected + " audit entries but they did not arrive");
    }

    @Test
    void loanStateChangesAreAuditedWithBeforeAndAfter() throws Exception {
        Branch branch = branchRepository.findAll().stream()
                .filter(b -> "BR-DHK-01".equals(b.getCode())).findFirst().orElseThrow();
        Member m = new Member();
        m.setMemberNo("MEM-AUD1");
        m.setBranch(branch);
        m.setNameEn("Audit Tester");
        m.setDob(LocalDate.of(1990, 1, 1));
        m.setGender(Gender.FEMALE);
        m.setNid("4000000001");
        m.setPhone("01711111111");
        m = memberRepository.save(m);

        ProductResponse product = productService.search(null, null, ProductStatus.ACTIVE, null, null, Pageable.unpaged())
                .getContent().stream()
                .filter(p -> p.minAmount().compareTo(new BigDecimal("12000")) <= 0
                        && p.maxAmount().compareTo(new BigDecimal("12000")) >= 0)
                .findFirst().orElseThrow();
        int tenure = product.allowedTenures().stream().sorted().findFirst().orElseThrow();

        loginAs("officer_rina");
        LoanResponse loan = loanService.create(new CreateLoanRequest(m.getId(), product.id(),
                new BigDecimal("12000.00"), tenure, "Cow", "Guarantor", "01722222222", null), "officer_rina");
        loanService.submit(loan.id(), "officer_rina");
        loginAs("po_manager");
        loanService.approve(loan.id(), null, "po_manager");
        loanService.disburse(loan.id(), new DisburseRequest(DisbursementMethod.CASH, null, LocalDate.now()), "po_manager");

        List<AuditLog> logs = await(() -> auditService.search(null, "Loan", loan.id(), null, null, null,
                PageRequest.of(0, 20)), 4);
        assertThat(logs).extracting(AuditLog::getAction)
                .containsExactlyInAnyOrder("CREATE", "SUBMIT", "APPROVE", "DISBURSE");

        AuditLog approve = logs.stream().filter(l -> "APPROVE".equals(l.getAction())).findFirst().orElseThrow();
        assertThat(approve.getUsername()).isEqualTo("po_manager");
        assertThat(approve.getBefore()).containsEntry("status", "SUBMITTED");
        assertThat(approve.getAfter()).containsEntry("status", "APPROVED");

        AuditLog create = logs.stream().filter(l -> "CREATE".equals(l.getAction())).findFirst().orElseThrow();
        assertThat(create.getUsername()).isEqualTo("officer_rina");
        assertThat(create.getBefore()).isNull();

        // filters: wrong action finds nothing, user + action finds one
        assertThat(auditService.search("po_manager", "Loan", loan.id(), "DISBURSE", null, null, PageRequest.of(0, 20))
                .getTotalElements()).isEqualTo(1);
        assertThat(auditService.search(null, "Loan", loan.id(), "REJECT", null, null, PageRequest.of(0, 20))
                .getTotalElements()).isZero();
        assertThat(auditService.search(null, "Loan", loan.id(), null, LocalDate.now().plusDays(1), null,
                PageRequest.of(0, 20)).getTotalElements()).isZero();
    }

    @Test
    void poUpdateIsAuditedWithBeforeAndAfter() throws Exception {
        PoResponse po = poService.search(null, null, null, null, null, Pageable.ofSize(1)).getContent().get(0);
        loginAs("admin");
        String newName = "Audit Renamed " + System.nanoTime();
        poService.update(po.id(), new UpdatePoRequest(newName, po.registrationNo(), po.type(), po.division(),
                po.district(), po.upazila(), po.address(), po.contactName(), po.phone(), po.email(),
                po.website(), po.joinedOn(), po.creditLimit()));

        List<AuditLog> logs = await(() -> auditService.search("admin", "PO", po.id(), "UPDATE", null, null,
                PageRequest.of(0, 20)), 1);
        AuditLog log = logs.get(0);
        assertThat(log.getBefore()).containsEntry("name", po.name());
        assertThat(log.getAfter()).containsEntry("name", newName);
    }
}
