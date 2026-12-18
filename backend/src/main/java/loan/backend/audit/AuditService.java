package loan.backend.audit;

import loan.backend.common.exception.BadRequestException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class AuditService {

    private final ObjectProvider<MongoTemplate> mongo;

    public AuditService(ObjectProvider<MongoTemplate> mongo) {
        this.mongo = mongo;
    }

    public Page<AuditLog> search(String username, String entity, Long entityId, String action,
                                 LocalDate from, LocalDate to, Pageable pageable) {
        MongoTemplate template = mongo.getIfAvailable();
        if (template == null) {
            throw new IllegalStateException("MongoDB is not available");
        }
        if (from != null && to != null && to.isBefore(from)) {
            throw new BadRequestException("'to' must not be before 'from'");
        }

        List<Criteria> filters = new ArrayList<>();
        if (hasText(username)) {
            filters.add(Criteria.where("username").regex("^" + Pattern.quote(username.trim()) + "$", "i"));
        }
        if (hasText(entity)) {
            filters.add(Criteria.where("entity").regex("^" + Pattern.quote(entity.trim()) + "$", "i"));
        }
        if (entityId != null) {
            filters.add(Criteria.where("entityId").is(entityId));
        }
        if (hasText(action)) {
            filters.add(Criteria.where("action").regex("^" + Pattern.quote(action.trim()) + "$", "i"));
        }
        if (from != null || to != null) {
            Criteria ts = Criteria.where("ts");
            if (from != null) {
                ts = ts.gte(from.atStartOfDay().toInstant(ZoneOffset.UTC));
            }
            if (to != null) {
                ts = ts.lt(to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC));
            }
            filters.add(ts);
        }

        Query query = new Query();
        if (!filters.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(filters));
        }
        long total = template.count(query, AuditLog.class);
        query.with(pageable).with(org.springframework.data.domain.Sort.by(
                org.springframework.data.domain.Sort.Direction.DESC, "ts"));
        return new PageImpl<>(template.find(query, AuditLog.class), pageable, total);
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
