package loan.backend.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

/** Creates the audit_logs indexes at startup: {entity, entityId} and {username, ts desc}, plus {ts desc} for date ranges. */
@Component
public class AuditIndexes {

    private static final Logger log = LoggerFactory.getLogger(AuditIndexes.class);

    private final ObjectProvider<MongoTemplate> mongo;

    public AuditIndexes(ObjectProvider<MongoTemplate> mongo) {
        this.mongo = mongo;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void create() {
        MongoTemplate template = mongo.getIfAvailable();
        if (template == null) {
            return;
        }
        try {
            var ops = template.indexOps(AuditLog.class);
            ops.createIndex(new Index().on("entity", Sort.Direction.ASC).on("entityId", Sort.Direction.ASC));
            ops.createIndex(new Index().on("username", Sort.Direction.ASC).on("ts", Sort.Direction.DESC));
            ops.createIndex(new Index().on("ts", Sort.Direction.DESC));
        } catch (RuntimeException e) {
            log.warn("Could not create audit indexes: {}", e.getMessage());
        }
    }
}
