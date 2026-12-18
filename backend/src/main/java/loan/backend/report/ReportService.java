package loan.backend.report;

import loan.backend.report.dto.AgingBucket;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {

    private final AgingRepository agingRepository;

    @Cacheable(cacheNames = "aging", key = "#poId == null ? 'all' : #poId")
    public List<AgingBucket> aging(Long poId) {
        return agingRepository.aging(poId);
    }
}
