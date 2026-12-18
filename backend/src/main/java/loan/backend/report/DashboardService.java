package loan.backend.report;

import loan.backend.report.dto.DashboardResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final DashboardRepository dashboardRepository;

    @Cacheable(cacheNames = "dashboard", key = "#poId == null ? 'all' : #poId")
    public DashboardResponse dashboard(Long poId) {
        return dashboardRepository.load(poId);
    }
}
