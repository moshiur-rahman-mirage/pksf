package loan.backend.audit;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.util.Map;

/** What the services call: one line per audited change. */
@Component
@RequiredArgsConstructor
public class AuditPublisher {

    private final ApplicationEventPublisher events;

    public void publish(String entity, Long entityId, String action, Record before, Record after) {
        publish(entity, entityId, action, Snapshots.of(before), Snapshots.of(after));
    }

    public void publish(String entity, Long entityId, String action,
                        Map<String, Object> before, Map<String, Object> after) {
        events.publishEvent(new AuditEvent(Instant.now(), currentUser(), currentIp(),
                entity, entityId, action, before, after));
    }

    private static String currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() ? auth.getName() : "system";   // "system" = scheduled jobs
    }

    private static String currentIp() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        return attrs instanceof ServletRequestAttributes s ? s.getRequest().getRemoteAddr() : null;
    }
}
