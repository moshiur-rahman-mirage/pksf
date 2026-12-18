package loan.backend.audit;

import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/** Turns a response record into a plain map for the before/after fields of an audit entry. */
public final class Snapshots {

    private Snapshots() {
    }

    /** Numbers and booleans stay as they are, null stays null, everything else (dates, enums) becomes text. */
    public static Map<String, Object> of(Record r) {
        if (r == null) {
            return null;
        }
        Map<String, Object> map = new LinkedHashMap<>();
        try {
            for (RecordComponent c : r.getClass().getRecordComponents()) {
                Object v = c.getAccessor().invoke(r);
                map.put(c.getName(), normalize(v));
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot read " + r.getClass().getSimpleName() + " for audit", e);
        }
        return map;
    }

    private static Object normalize(Object v) {
        if (v == null || v instanceof String || v instanceof Boolean
                || v instanceof Long || v instanceof Integer || v instanceof BigDecimal) {
            return v;
        }
        return v.toString();
    }
}
