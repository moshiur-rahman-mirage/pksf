package loan.backend.report;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

/**
 * Clears the dashboard, chart and aging caches (FR-RPT-07).
 * Called after a disbursement, repayment, reversal or overdue run, because each of them changes the numbers.
 * Inside a transaction the cache is cleared only after the commit. Clearing earlier would let a
 * request that arrives before the commit cache the old numbers again for the next 5 minutes.
 */
@Component
@RequiredArgsConstructor
public class ReportCacheEvictor {

    static final List<String> CACHES = List.of("dashboard", "charts", "aging");

    private final CacheManager cacheManager;

    public void evictAll() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    clear();
                }
            });
        } else {
            clear();
        }
    }

    private void clear() {
        for (String name : CACHES) {
            Cache cache = cacheManager.getCache(name);
            if (cache != null) {
                cache.clear();
            }
        }
    }
}
