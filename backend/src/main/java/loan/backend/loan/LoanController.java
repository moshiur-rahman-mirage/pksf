package loan.backend.loan;

import jakarta.validation.Valid;
import loan.backend.common.web.SortWhitelist;
import loan.backend.config.AccessRules;
import loan.backend.loan.dto.*;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/loans")
@RequiredArgsConstructor
@PreAuthorize(AccessRules.LOAN_READ)
public class LoanController {

    private static final Set<String> SORTABLE =
            Set.of("id", "loanNo", "requestedAmount", "status", "createdAt", "disbursedOn");

    private final LoanService loanService;

    @GetMapping
    public Page<LoanResponse> search(@RequestParam(required = false) String q,
                                     @RequestParam(required = false) LoanStatus status,
                                     @RequestParam(required = false) Long memberId,
                                     @RequestParam(required = false) Long branchId,
                                     @RequestParam(required = false) Long productId,
                                     @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return loanService.search(q, status, memberId, branchId, productId,
                SortWhitelist.check(pageable, SORTABLE));
    }

    @GetMapping("/{id}")
    public LoanResponse one(@PathVariable Long id) {
        return loanService.findById(id);
    }

    @GetMapping("/{id}/schedule")
    public List<LoanScheduleResponse> schedule(@PathVariable Long id) {
        return loanService.schedule(id);
    }

    @GetMapping("/{id}/history")
    public List<LoanEventResponse> history(@PathVariable Long id) {
        return loanService.history(id);
    }

    @PostMapping
    @PreAuthorize(AccessRules.LOAN_APPLY)
    @ResponseStatus(HttpStatus.CREATED)
    public LoanResponse create(@Valid @RequestBody CreateLoanRequest req, Authentication auth) {
        return loanService.create(req, auth.getName());
    }

    @PutMapping("/{id}")
    @PreAuthorize(AccessRules.LOAN_APPLY)
    public LoanResponse update(@PathVariable Long id, @Valid @RequestBody UpdateLoanRequest req) {
        return loanService.update(id, req);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize(AccessRules.LOAN_APPLY)
    public LoanResponse submit(@PathVariable Long id, Authentication auth) {
        return loanService.submit(id, auth.getName());
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize(AccessRules.LOAN_DECIDE)
    public LoanResponse approve(@PathVariable Long id,
                                @Valid @RequestBody(required = false) ApproveLoanRequest req,
                                Authentication auth) {
        return loanService.approve(id, req, auth.getName());
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize(AccessRules.LOAN_DECIDE)
    public LoanResponse reject(@PathVariable Long id, @Valid @RequestBody DecisionRequest req, Authentication auth) {
        return loanService.reject(id, req, auth.getName());
    }

    @PostMapping("/{id}/return")
    @PreAuthorize(AccessRules.LOAN_DECIDE)
    public LoanResponse returnForCorrection(@PathVariable Long id, @Valid @RequestBody DecisionRequest req,
                                            Authentication auth) {
        return loanService.returnForCorrection(id, req, auth.getName());
    }

    @PostMapping("/{id}/disburse")
    @PreAuthorize(AccessRules.LOAN_DECIDE)
    public LoanResponse disburse(@PathVariable Long id, @Valid @RequestBody DisburseRequest req, Authentication auth) {
        return loanService.disburse(id, req, auth.getName());
    }
}
