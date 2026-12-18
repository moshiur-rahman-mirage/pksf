package loan.backend.report;

import loan.backend.config.AccessRules;
import loan.backend.report.dto.MonthlyDisbursement;
import loan.backend.report.dto.PoOutstanding;
import loan.backend.report.dto.StatusCount;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** FR-RPT-02 chart data. */
@RestController
@RequestMapping("/dashboard/charts")
@RequiredArgsConstructor
@PreAuthorize(AccessRules.READ_ALL)
public class ChartController {

    private final ChartService chartService;

    /** Disbursed amount and loan count per month, last 12 months. */
    @GetMapping("/disbursement-trend")
    public List<MonthlyDisbursement> disbursementTrend(@RequestParam(required = false) Long poId) {
        return chartService.disbursementTrend(poId);
    }

    /** Top 10 POs by outstanding. Always across all POs, so it has no poId filter. */
    @GetMapping("/top-pos")
    public List<PoOutstanding> topPos() {
        return chartService.topPos();
    }

    /** Number and amount of loans per status. */
    @GetMapping("/status-distribution")
    public List<StatusCount> statusDistribution(@RequestParam(required = false) Long poId) {
        return chartService.statusDistribution(poId);
    }
}
