package loan.backend.report;

import loan.backend.report.dto.MonthlyDisbursement;
import loan.backend.report.dto.PoOutstanding;
import loan.backend.report.dto.StatusCount;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChartService {

    private static final int TOP_POS = 10;

    private final ChartRepository chartRepository;

    @Cacheable(cacheNames = "charts", key = "'trend:' + (#poId == null ? 'all' : #poId)")
    public List<MonthlyDisbursement> disbursementTrend(Long poId) {
        return chartRepository.disbursementTrend(poId);
    }

    @Cacheable(cacheNames = "charts", key = "'top-pos'")
    public List<PoOutstanding> topPos() {
        return chartRepository.topPosByOutstanding(TOP_POS);
    }

    @Cacheable(cacheNames = "charts", key = "'status:' + (#poId == null ? 'all' : #poId)")
    public List<StatusCount> statusDistribution(Long poId) {
        return chartRepository.statusDistribution(poId);
    }
}
