package loan.backend.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Saves audit events to MongoDB on a background thread.
 * Runs after the database commit, so a rolled-back change leaves no audit entry.
 * A MongoDB failure is logged and never breaks the business request.
 */
@Component
public class AuditListener {

    private static final Logger log = LoggerFactory.getLogger(AuditListener.class);

    private final ObjectProvider<MongoTemplate> mongo;

    public AuditListener(ObjectProvider<MongoTemplate> mongo) {
        this.mongo = mongo;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(AuditEvent e) {
        MongoTemplate template = mongo.getIfAvailable();
        if (template == null) {
            return;   // MongoDB switched off (some tests)
        }
        try {
            AuditLog doc = new AuditLog();
            doc.setTs(e.ts());
            doc.setUsername(e.username());
            doc.setIp(e.ip());
            doc.setEntity(e.entity());
            doc.setEntityId(e.entityId());
            doc.setAction(e.action());
            doc.setBefore(e.before());
            doc.setAfter(e.after());
            template.save(doc);
        } catch (RuntimeException ex) {
            log.error("Could not save audit entry {} {} {}", e.entity(), e.entityId(), e.action(), ex);
        }
    }
}
