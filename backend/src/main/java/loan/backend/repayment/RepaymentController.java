package loan.backend.repayment;

import jakarta.validation.Valid;
import loan.backend.config.AccessRules;
import loan.backend.repayment.dto.DueResponse;
import loan.backend.repayment.dto.RecordRepaymentRequest;
import loan.backend.repayment.dto.RepaymentResponse;
import loan.backend.repayment.dto.ReverseRepaymentRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@PreAuthorize(AccessRules.LOAN_READ)
public class RepaymentController {

    private final RepaymentService repaymentService;

    @GetMapping("/loans/{loanId}/repayments")
    public List<RepaymentResponse> history(@PathVariable Long loanId) {
        return repaymentService.history(loanId);
    }

    @GetMapping("/loans/{loanId}/due")
    public DueResponse due(@PathVariable Long loanId) {
        return repaymentService.due(loanId);
    }

    /** Send an Idempotency-Key header (a fresh UUID per form submit): the same key never records two payments. */
    @PostMapping("/loans/{loanId}/repayments")
    @PreAuthorize(AccessRules.LOAN_APPLY)
    @ResponseStatus(HttpStatus.CREATED)
    public RepaymentResponse record(@PathVariable Long loanId,
                                    @Valid @RequestBody RecordRepaymentRequest req,
                                    @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                    Authentication auth) {
        return repaymentService.record(loanId, req, auth.getName(), idempotencyKey);
    }

    @PostMapping("/repayments/{id}/reverse")
    @PreAuthorize(AccessRules.LOAN_DECIDE)
    @ResponseStatus(HttpStatus.CREATED)
    public RepaymentResponse reverse(@PathVariable Long id,
                                     @Valid @RequestBody ReverseRepaymentRequest req,
                                     Authentication auth) {
        return repaymentService.reverse(id, req.reason(), auth.getName());
    }
}
