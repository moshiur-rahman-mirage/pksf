package loan.backend.audit;

import java.time.Instant;
import java.util.Map;

/**
 * Published by the services, saved to MongoDB by AuditListener.
 * who / when / ip are captured on the request thread, because the listener runs on another one.
 */
public record AuditEvent(Instant ts, String username, String ip, String entity, Long entityId, String action,
                         Map<String, Object> before, Map<String, Object> after) {
}
