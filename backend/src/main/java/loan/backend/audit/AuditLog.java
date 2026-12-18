package loan.backend.audit;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;

/** One audit entry (FR-AUD-01), stored in the MongoDB collection audit_logs. Indexes: see AuditIndexes. */
@Getter
@Setter
@Document("audit_logs")
public class AuditLog {

    @Id
    private String id;
    private Instant ts;
    private String username;
    private String ip;
    private String entity;
    private Long entityId;
    private String action;
    private Map<String, Object> before;
    private Map<String, Object> after;
}
