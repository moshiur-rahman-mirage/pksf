package loan.backend.repayment;

import loan.backend.audit.AuditPublisher;
import loan.backend.common.exception.BadRequestException;
import loan.backend.common.exception.BusinessConflictException;
import loan.backend.common.exception.ResourceNotFoundException;
import loan.backend.loan.Loan;
import loan.backend.loan.LoanEvent;
import loan.backend.loan.LoanEventRepository;
import loan.backend.loan.LoanRepository;
import loan.backend.loan.LoanSchedule;
import loan.backend.loan.LoanScheduleRepository;
import loan.backend.loan.LoanStatus;
import loan.backend.report.ReportCacheEvictor;
import loan.backend.repayment.RepaymentAllocator.Due;
import loan.backend.repayment.RepaymentAllocator.Part;
import loan.backend.repayment.dto.DueResponse;
import loan.backend.repayment.dto.RecordRepaymentRequest;
import loan.backend.repayment.dto.RepaymentResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class RepaymentService {

    private final LoanRepository loanRepository;
    private final LoanScheduleRepository scheduleRepository;
    private final LoanEventRepository eventRepository;
    private final RepaymentRepository repaymentRepository;
    private final RepaymentAllocationRepository allocationRepository;
    private final IdempotencyStore idempotencyStore;
    private final ReportCacheEvictor reportCache;
    private final AuditPublisher audit;
    private final TransactionTemplate tx;

    public RepaymentService(LoanRepository loanRepository, LoanScheduleRepository scheduleRepository,
                            LoanEventRepository eventRepository, RepaymentRepository repaymentRepository,
                            RepaymentAllocationRepository allocationRepository, IdempotencyStore idempotencyStore,
                            ReportCacheEvictor reportCache, AuditPublisher audit,
                            PlatformTransactionManager txManager) {
        this.loanRepository = loanRepository;
        this.scheduleRepository = scheduleRepository;
        this.eventRepository = eventRepository;
        this.repaymentRepository = repaymentRepository;
        this.allocationRepository = allocationRepository;
        this.idempotencyStore = idempotencyStore;
        this.reportCache = reportCache;
        this.audit = audit;
        this.tx = new TransactionTemplate(txManager);
    }

    // ---------- reads ----------

    @Transactional(readOnly = true)
    public List<RepaymentResponse> history(Long loanId) {
        loanRepository.findById(loanId).orElseThrow(() -> notFound(loanId));
        return toResponses(repaymentRepository.findByLoanIdOrderByIdDesc(loanId));
    }

    @Transactional(readOnly = true)
    public DueResponse due(Long loanId) {
        Loan loan = loanRepository.findById(loanId).orElseThrow(() -> notFound(loanId));
        List<LoanSchedule> open = scheduleRepository.findByLoanIdOrderByInstallmentNo(loanId).stream()
                .filter(s -> s.remaining().signum() > 0).toList();

        LocalDate today = LocalDate.now();
        BigDecimal dueNow = open.stream().filter(s -> !s.getDueDate().isAfter(today))
                .map(LoanSchedule::remaining).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        Optional<LoanSchedule> next = open.stream().findFirst();

        return new DueResponse(loan.getId(), loan.getLoanNo(),
                loan.getOutstandingAmount() != null ? loan.getOutstandingAmount() : BigDecimal.ZERO.setScale(2),
                dueNow,
                next.map(LoanSchedule::getInstallmentNo).orElse(null),
                next.map(LoanSchedule::getDueDate).orElse(null),
                next.map(LoanSchedule::remaining).orElse(null));
    }

    // ---------- record a payment (FR-RP-03, FR-RP-04) ----------

    /**
     * Not @Transactional itself: the idempotency check wraps the transaction, so the key is only
     * marked "done" after the payment is really committed.
     */
    public RepaymentResponse record(Long loanId, RecordRepaymentRequest req, String actor, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return tx.execute(s -> doRecord(loanId, req, actor, null));
        }
        if (idempotencyKey.length() > 100) {
            throw new BadRequestException("Idempotency-Key must be at most 100 characters");
        }

        // Already stored (even if Redis lost the key): answer with the same payment again.
        Optional<Repayment> existing = tx.execute(s -> repaymentRepository.findByLoanIdAndIdempotencyKey(loanId, idempotencyKey));
        if (existing != null && existing.isPresent()) {
            return tx.execute(s -> toResponses(List.of(repaymentRepository.findById(existing.get().getId()).orElseThrow())).get(0));
        }

        String redisKey = "idem:repayment:" + loanId + ":" + idempotencyKey;
        if (!idempotencyStore.claim(redisKey)) {
            Optional<Long> done = idempotencyStore.result(redisKey);
            if (done.isPresent()) {
                return tx.execute(s -> toResponses(List.of(repaymentRepository.findById(done.get()).orElseThrow())).get(0));
            }
            throw new BusinessConflictException("A request with this Idempotency-Key is still being processed");
        }

        try {
            RepaymentResponse response = tx.execute(s -> doRecord(loanId, req, actor, idempotencyKey));
            idempotencyStore.complete(redisKey, response.id());
            return response;
        } catch (RuntimeException e) {
            idempotencyStore.release(redisKey);
            throw e;
        }
    }

    private RepaymentResponse doRecord(Long loanId, RecordRepaymentRequest req, String actor, String idempotencyKey) {
        Loan loan = lockLoan(loanId);
        BigDecimal outstandingBefore = loan.getOutstandingAmount();
        LoanStatus statusBefore = loan.getStatus();
        if (loan.getStatus() != LoanStatus.DISBURSED) {
            throw new BusinessConflictException("Repayments can only be recorded on a DISBURSED loan (status is "
                    + loan.getStatus() + ")");
        }

        List<LoanSchedule> schedule = scheduleRepository.findByLoanIdOrderByInstallmentNo(loanId);
        List<Due> dues = schedule.stream()
                .filter(s -> s.remaining().signum() > 0)
                .map(s -> new Due(s.getInstallmentNo(), s.remainingFee(), s.remainingInterest(), s.remainingPrincipal()))
                .toList();

        RepaymentAllocator.Result result = RepaymentAllocator.allocate(dues, req.amount());
        if (result.leftover().signum() > 0) {
            throw new BadRequestException("Amount " + req.amount() + " is more than the outstanding balance "
                    + loan.getOutstandingAmount());
        }

        Repayment repayment = new Repayment();
        repayment.setLoan(loan);
        repayment.setReceiptNo(nextReceiptNo());
        repayment.setType(RepaymentType.PAYMENT);
        repayment.setAmount(req.amount());
        repayment.setPaidOn(req.paidOn() != null ? req.paidOn() : LocalDate.now());
        repayment.setMethod(req.method());
        repayment.setReference(req.reference());
        repayment.setReceivedBy(actor);
        repayment.setIdempotencyKey(idempotencyKey);
        repayment = repaymentRepository.save(repayment);

        applyParts(loan, schedule, repayment, result.parts(), 1);

        loan.setOutstandingAmount(loan.getOutstandingAmount().subtract(req.amount()));
        if (loan.getOutstandingAmount().signum() == 0) {
            closeLoan(loan, actor);   // FR-RP-06 / FR-LN-10: paid in full
        }
        reportCache.evictAll();
        auditPayment("PAYMENT", repayment, loan, statusBefore, outstandingBefore);
        return toResponses(List.of(repayment)).get(0);
    }

    // ---------- reversal (FR-RP-05) ----------

    /** Adds a REVERSAL entry that undoes the payment; the original row is only flagged, never deleted. */
    public RepaymentResponse reverse(Long repaymentId, String reason, String actor) {
        return tx.execute(status -> {
            Repayment original = repaymentRepository.findById(repaymentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Repayment not found: " + repaymentId));
            Loan loan = lockLoan(original.getLoan().getId());
            BigDecimal outstandingBefore = loan.getOutstandingAmount();
            LoanStatus statusBefore = loan.getStatus();

            if (original.getType() != RepaymentType.PAYMENT) {
                throw new BusinessConflictException("Only a payment can be reversed");
            }
            if (original.isReversed() || repaymentRepository.existsByReversesId(original.getId())) {
                throw new BusinessConflictException("This payment was already reversed");
            }
            if (loan.getStatus() != LoanStatus.DISBURSED) {
                throw new BusinessConflictException("A payment can only be reversed while the loan is DISBURSED (status is "
                        + loan.getStatus() + ")");
            }

            List<LoanSchedule> schedule = scheduleRepository.findByLoanIdOrderByInstallmentNo(loan.getId());
            List<Part> parts = allocationRepository.findByRepaymentIdOrderByInstallmentNo(original.getId()).stream()
                    .map(a -> new Part(a.getInstallmentNo(), a.getFeePart(), a.getInterestPart(), a.getPrincipalPart()))
                    .toList();

            Repayment reversal = new Repayment();
            reversal.setLoan(loan);
            reversal.setReceiptNo(nextReceiptNo());
            reversal.setType(RepaymentType.REVERSAL);
            reversal.setAmount(original.getAmount());
            reversal.setPaidOn(LocalDate.now());
            reversal.setMethod(original.getMethod());
            reversal.setReference(original.getReceiptNo());
            reversal.setReceivedBy(actor);
            reversal.setReversesId(original.getId());
            reversal.setReason(reason);
            reversal = repaymentRepository.save(reversal);

            applyParts(loan, schedule, reversal, parts, -1);

            original.setReversed(true);
            loan.setOutstandingAmount(loan.getOutstandingAmount().add(original.getAmount()));
            reportCache.evictAll();
            auditPayment("REVERSAL", reversal, loan, statusBefore, outstandingBefore);
            return toResponses(List.of(reversal)).get(0);
        });
    }

    // ---------- helpers ----------

    /** Audit entry for a payment or reversal: the loan balance and status before and after. */
    private void auditPayment(String action, Repayment r, Loan loan, LoanStatus statusBefore, BigDecimal outstandingBefore) {
        Map<String, Object> before = new java.util.LinkedHashMap<>();
        before.put("loanStatus", statusBefore.name());
        before.put("outstandingAmount", outstandingBefore);
        Map<String, Object> after = new java.util.LinkedHashMap<>();
        after.put("loanId", loan.getId());
        after.put("receiptNo", r.getReceiptNo());
        after.put("amount", r.getAmount());
        after.put("method", r.getMethod().name());
        after.put("loanStatus", loan.getStatus().name());
        after.put("outstandingAmount", loan.getOutstandingAmount());
        audit.publish("Repayment", r.getId(), action, before, after);
    }

    /** Writes the allocation rows and moves the paid amounts on the installments. sign: +1 payment, -1 reversal. */
    private void applyParts(Loan loan, List<LoanSchedule> schedule, Repayment repayment, List<Part> parts, int sign) {
        Map<Integer, LoanSchedule> byNo = schedule.stream()
                .collect(Collectors.toMap(LoanSchedule::getInstallmentNo, Function.identity()));
        LocalDate today = LocalDate.now();

        for (Part p : parts) {
            LoanSchedule s = byNo.get(p.installmentNo());
            BigDecimal fee = signed(p.fee(), sign);
            BigDecimal interest = signed(p.interest(), sign);
            BigDecimal principal = signed(p.principal(), sign);

            s.setPaidFee(s.getPaidFee().add(fee));
            s.setPaidInterest(s.getPaidInterest().add(interest));
            s.setPaidPrincipal(s.getPaidPrincipal().add(principal));
            s.setPaidAmount(s.getPaidFee().add(s.getPaidInterest()).add(s.getPaidPrincipal()));

            if (s.remaining().signum() == 0) {
                s.setStatus("PAID");
            } else {
                boolean late = today.isAfter(s.getDueDate().plusDays(loan.getGraceDays()));
                s.setStatus(late ? "OVERDUE" : "PENDING");
            }

            RepaymentAllocation a = new RepaymentAllocation();
            a.setRepaymentId(repayment.getId());
            a.setInstallmentNo(p.installmentNo());
            a.setFeePart(fee);
            a.setInterestPart(interest);
            a.setPrincipalPart(principal);
            allocationRepository.save(a);
        }
    }

    private void closeLoan(Loan loan, String actor) {
        LoanStatus from = loan.getStatus();
        from.requireMoveTo(LoanStatus.CLOSED);
        loan.setStatus(LoanStatus.CLOSED);

        LoanEvent e = new LoanEvent();
        e.setLoanId(loan.getId());
        e.setFromStatus(from);
        e.setToStatus(LoanStatus.CLOSED);
        e.setActor(actor);
        e.setReason("Fully repaid");
        eventRepository.save(e);
    }

    private Loan lockLoan(Long loanId) {
        return loanRepository.findByIdForUpdate(loanId).orElseThrow(() -> notFound(loanId));
    }

    private List<RepaymentResponse> toResponses(List<Repayment> repayments) {
        if (repayments.isEmpty()) {
            return List.of();
        }
        Map<Long, List<RepaymentAllocation>> byRepayment = allocationRepository
                .findByRepaymentIdInOrderByInstallmentNo(repayments.stream().map(Repayment::getId).toList())
                .stream().collect(Collectors.groupingBy(RepaymentAllocation::getRepaymentId));
        return repayments.stream()
                .sorted(Comparator.comparing(Repayment::getId).reversed())
                .map(r -> RepaymentResponse.from(r, byRepayment.getOrDefault(r.getId(), List.of())))
                .toList();
    }

    private static BigDecimal signed(BigDecimal value, int sign) {
        return sign < 0 ? value.negate() : value;
    }

    private String nextReceiptNo() {
        return String.format("RCP-%d-%08d", LocalDate.now().getYear(), repaymentRepository.nextReceiptSeq());
    }

    private static ResourceNotFoundException notFound(Long loanId) {
        return new ResourceNotFoundException("Loan not found: " + loanId);
    }
}
