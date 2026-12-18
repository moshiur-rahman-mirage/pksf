package loan.backend.audit;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/audit-logs")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('AUDITOR','SUPER_ADMIN')")
public class AuditController {

    private final AuditService auditService;

    /** Read-only audit viewer. Newest first; the sort in the request is ignored. */
    @GetMapping
    public Page<AuditLog> search(@RequestParam(required = false) String username,
                                 @RequestParam(required = false) String entity,
                                 @RequestParam(required = false) Long entityId,
                                 @RequestParam(required = false) String action,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                 @PageableDefault(size = 20) Pageable pageable) {
        Pageable unsorted = Pageable.ofSize(Math.min(pageable.getPageSize(), 100)).withPage(pageable.getPageNumber());
        return auditService.search(username, entity, entityId, action, from, to, unsorted);
    }
}
