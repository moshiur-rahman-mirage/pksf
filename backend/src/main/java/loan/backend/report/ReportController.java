package loan.backend.report;

import loan.backend.config.AccessRules;
import loan.backend.report.dto.AgingBucket;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
@PreAuthorize(AccessRules.READ_ALL)
public class ReportController {

    private final ReportService reportService;

    /** FR-RPT-04: overdue loans and their outstanding in 1-30, 31-60, 61-90 and 90+ day buckets. */
    @GetMapping("/aging")
    public List<AgingBucket> aging(@RequestParam(required = false) Long poId) {
        return reportService.aging(poId);
    }
}
