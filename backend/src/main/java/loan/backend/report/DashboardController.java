package loan.backend.report;

import loan.backend.config.AccessRules;
import loan.backend.report.dto.DashboardResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@PreAuthorize(AccessRules.READ_ALL)
public class DashboardController {

    private final DashboardService dashboardService;

    /** FR-RPT-01. Without poId the KPIs cover every PO. */
    @GetMapping("/dashboard")
    public DashboardResponse dashboard(@RequestParam(required = false) Long poId) {
        return dashboardService.dashboard(poId);
    }
}
