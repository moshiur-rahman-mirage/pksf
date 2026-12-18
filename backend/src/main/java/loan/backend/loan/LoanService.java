package loan.backend.loan;

import loan.backend.audit.AuditPublisher;
import loan.backend.branch.Branch;
import loan.backend.common.exception.BadRequestException;
import loan.backend.common.exception.BusinessConflictException;
import loan.backend.common.exception.ResourceNotFoundException;
import loan.backend.loan.dto.*;
import loan.backend.member.Member;
import loan.backend.member.MemberRepository;
import loan.backend.member.MemberStatus;
import loan.backend.product.LoanProduct;
import loan.backend.product.ProductService;
import loan.backend.product.ProductStatus;
import loan.backend.product.schedule.Installment;
import loan.backend.product.schedule.ScheduleCalculators;
import loan.backend.report.ReportCacheEvictor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class LoanService {

    /** Loans that still count against the "max active loans per member" rule. */
    private static final Set<LoanStatus> ACTIVE =
            EnumSet.of(LoanStatus.DRAFT, LoanStatus.SUBMITTED, LoanStatus.RETURNED,
                    LoanStatus.APPROVED, LoanStatus.DISBURSED);

    private final LoanRepository loanRepository;
    private final LoanScheduleRepository scheduleRepository;
    private final LoanEventRepository eventRepository;
    private final MemberRepository memberRepository;
    private final ProductService productService;
    private final ScheduleCalculators scheduleCalculators;
    private final ReportCacheEvictor reportCache;
    private final AuditPublisher audit;

    @Value("${app.loan.max-active-loans:3}")
    private int maxActiveLoans;

    // ---------- reads ----------

    @Transactional(readOnly = true)
    public Page<LoanResponse> search(String q, LoanStatus status, Long memberId, Long branchId,
                                     Long productId, Pageable pageable) {
        return loanRepository.findAll(LoanSpecifications.search(q, status, memberId, branchId, productId), pageable)
                .map(LoanResponse::from);
    }

    @Transactional(readOnly = true)
    public LoanResponse findById(Long id) {
        return LoanResponse.from(getOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<LoanScheduleResponse> schedule(Long id) {
        getOrThrow(id);
        return scheduleRepository.findByLoanIdOrderByInstallmentNo(id).stream()
                .map(LoanScheduleResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<LoanEventResponse> history(Long id) {
        getOrThrow(id);
        return eventRepository.findByLoanIdOrderByIdAsc(id).stream().map(LoanEventResponse::from).toList();
    }

    // ---------- application (FR-LN-01, FR-LN-02) ----------

    public LoanResponse create(CreateLoanRequest req, String actor) {
        Member member = memberRepository.findById(req.memberId())
                .orElseThrow(() -> new ResourceNotFoundException("Member not found: " + req.memberId()));
        LoanProduct product = productService.getOrThrow(req.productId());

        checkMember(member);
        checkProduct(product, member);
        productService.validateTerms(product, req.amount(), req.tenure());

        long active = loanRepository.countByMemberIdAndStatusIn(member.getId(), ACTIVE);
        if (active >= maxActiveLoans) {
            throw new BusinessConflictException("Member already has " + active
                    + " active loans (maximum " + maxActiveLoans + ")");
        }

        Branch branch = member.getBranch();
        Loan loan = new Loan();
        loan.setLoanNo(nextLoanNo(branch));
        loan.setMember(member);
        loan.setProduct(product);
        loan.setBranch(branch);
        loan.setRequestedAmount(req.amount());
        loan.setTenure(req.tenure());
        loan.setPurpose(req.purpose().trim());
        loan.setGuarantorName(req.guarantorName().trim());
        loan.setGuarantorPhone(req.guarantorPhone());
        loan.setGuarantorRelation(req.guarantorRelation());
        loan.setStatus(LoanStatus.DRAFT);
        loan.setRatePa(product.getRatePa());
        loan.setInterestMethod(product.getInterestMethod());
        loan.setFrequency(product.getFrequency());
        loan.setProcessingFeePct(product.getProcessingFeePct());
        loan.setLateFeePct(product.getLateFeePct());
        loan.setGraceDays(product.getGraceDays());
        loan.setAppliedBy(actor);

        Loan saved = loanRepository.save(loan);
        recordEvent(saved, null, LoanStatus.DRAFT, actor, null);
        LoanResponse created = LoanResponse.from(saved);
        audit.publish("Loan", saved.getId(), "CREATE", null, created);
        return created;
    }

    /** Edit while the application is still with the field officer (DRAFT or RETURNED). */
    public LoanResponse update(Long id, UpdateLoanRequest req) {
        Loan loan = getOrThrow(id);
        if (loan.getStatus() != LoanStatus.DRAFT && loan.getStatus() != LoanStatus.RETURNED) {
            throw new BusinessConflictException("Only a DRAFT or RETURNED loan can be edited");
        }
        productService.validateTerms(loan.getProduct(), req.amount(), req.tenure());
        LoanResponse before = LoanResponse.from(loan);

        loan.setRequestedAmount(req.amount());
        loan.setTenure(req.tenure());
        loan.setPurpose(req.purpose().trim());
        loan.setGuarantorName(req.guarantorName().trim());
        loan.setGuarantorPhone(req.guarantorPhone());
        loan.setGuarantorRelation(req.guarantorRelation());
        LoanResponse after = LoanResponse.from(loan);
        audit.publish("Loan", id, "UPDATE", before, after);
        return after;
    }

    // ---------- workflow (FR-LN-03, FR-LN-04, FR-LN-06) ----------

    public LoanResponse submit(Long id, String actor) {
        Loan loan = getOrThrow(id);
        LoanResponse before = LoanResponse.from(loan);
        move(loan, LoanStatus.SUBMITTED, actor, null);
        loan.setSubmittedAt(LocalDateTime.now());
        return audited("SUBMIT", loan, before);
    }

    public LoanResponse approve(Long id, ApproveLoanRequest req, String actor) {
        Loan loan = getOrThrow(id);
        loan.getStatus().requireMoveTo(LoanStatus.APPROVED);
        LoanResponse before = LoanResponse.from(loan);

        if (actor.equals(loan.getAppliedBy())) {
            throw new BusinessConflictException("The approver must be a different person from the one who created the application");
        }

        BigDecimal approved = req != null && req.approvedAmount() != null
                ? req.approvedAmount() : loan.getRequestedAmount();
        if (approved.compareTo(loan.getRequestedAmount()) > 0) {
            throw new BadRequestException("approvedAmount cannot be higher than the requested amount "
                    + loan.getRequestedAmount());
        }
        productService.validateTerms(loan.getProduct(), approved, loan.getTenure());

        loan.setApprovedAmount(approved);
        decide(loan, LoanStatus.APPROVED, actor, null);
        return audited("APPROVE", loan, before);
    }

    public LoanResponse reject(Long id, DecisionRequest req, String actor) {
        Loan loan = getOrThrow(id);
        LoanResponse before = LoanResponse.from(loan);
        decide(loan, LoanStatus.REJECTED, actor, req.reason());
        return audited("REJECT", loan, before);
    }

    public LoanResponse returnForCorrection(Long id, DecisionRequest req, String actor) {
        Loan loan = getOrThrow(id);
        LoanResponse before = LoanResponse.from(loan);
        decide(loan, LoanStatus.RETURNED, actor, req.reason());
        return audited("RETURN", loan, before);
    }

    // ---------- disbursement (FR-LN-05) ----------

    /** One transaction: status, schedule rows, fee and history are saved together or not at all. */
    public LoanResponse disburse(Long id, DisburseRequest req, String actor) {
        Loan loan = getOrThrow(id);
        loan.getStatus().requireMoveTo(LoanStatus.DISBURSED);
        LoanResponse before = LoanResponse.from(loan);

        LocalDate date = req.date() != null ? req.date() : LocalDate.now();
        BigDecimal amount = loan.effectiveAmount();

        List<Installment> rows = scheduleCalculators.forMethod(loan.getInterestMethod())
                .schedule(amount, loan.getRatePa(), loan.getTenure(), loan.getFrequency(), date);

        for (Installment i : rows) {
            LoanSchedule s = new LoanSchedule();
            s.setLoan(loan);
            s.setInstallmentNo(i.no());
            s.setDueDate(i.dueDate());
            s.setPrincipalDue(i.principal());
            s.setInterestDue(i.interest());
            s.setTotalDue(i.total());
            s.setOutstanding(i.outstanding());
            scheduleRepository.save(s);
        }

        BigDecimal zero = BigDecimal.ZERO.setScale(2);
        loan.setTotalInterest(rows.stream().map(Installment::interest).reduce(zero, BigDecimal::add));
        loan.setTotalPayable(rows.stream().map(Installment::total).reduce(zero, BigDecimal::add));
        loan.setOutstandingAmount(loan.getTotalPayable());
        loan.setProcessingFee(amount.multiply(loan.getProcessingFeePct())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));

        loan.setDisbursedOn(date);
        loan.setDisbursedBy(actor);
        loan.setDisbursementMethod(req.method());
        loan.setDisbursementRef(req.reference());
        move(loan, LoanStatus.DISBURSED, actor, null);
        reportCache.evictAll();
        return audited("DISBURSE", loan, before);
    }

    // ---------- helpers ----------

    @Transactional(readOnly = true)
    public Loan getOrThrow(Long id) {
        return loanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found: " + id));
    }

    private void decide(Loan loan, LoanStatus next, String actor, String reason) {
        move(loan, next, actor, reason);
        loan.setDecidedBy(actor);
        loan.setDecidedAt(LocalDateTime.now());
        loan.setDecisionReason(reason);
    }

    /** The only place that changes a loan's status: checks the state machine and writes the history. */
    /** FR-AUD-01: records the state change with the loan as it was and as it is now. */
    private LoanResponse audited(String action, Loan loan, LoanResponse before) {
        LoanResponse after = LoanResponse.from(loan);
        audit.publish("Loan", loan.getId(), action, before, after);
        return after;
    }

    private void move(Loan loan, LoanStatus next, String actor, String reason) {
        LoanStatus from = loan.getStatus();
        from.requireMoveTo(next);
        loan.setStatus(next);
        recordEvent(loan, from, next, actor, reason);
    }

    private void recordEvent(Loan loan, LoanStatus from, LoanStatus to, String actor, String reason) {
        LoanEvent e = new LoanEvent();
        e.setLoanId(loan.getId());
        e.setFromStatus(from);
        e.setToStatus(to);
        e.setActor(actor);
        e.setReason(reason);
        eventRepository.save(e);
    }

    private void checkMember(Member member) {
        if (member.getStatus() != MemberStatus.ACTIVE) {
            throw new BusinessConflictException("Member is not active (status " + member.getStatus() + ")");
        }
    }

    private void checkProduct(LoanProduct product, Member member) {
        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new BusinessConflictException("Loan product is retired: " + product.getCode());
        }
        int age = Period.between(member.getDob(), LocalDate.now()).getYears();
        if (product.getMinAge() != null && age < product.getMinAge()
                || product.getMaxAge() != null && age > product.getMaxAge()) {
            throw new BusinessConflictException("Member age " + age + " is outside the product's age range");
        }
        if (product.getEligibleGender() != null && product.getEligibleGender() != member.getGender()) {
            throw new BusinessConflictException("This product is only for " + product.getEligibleGender() + " members");
        }
    }

    /** Like PO-DEMO-BR-DHK-01-2026-000123 (FR-LN-07). */
    private String nextLoanNo(Branch branch) {
        return String.format("%s-%s-%d-%06d", branch.getPo().getCode(), branch.getCode(),
                LocalDate.now().getYear(), loanRepository.nextLoanSeq());
    }
}
