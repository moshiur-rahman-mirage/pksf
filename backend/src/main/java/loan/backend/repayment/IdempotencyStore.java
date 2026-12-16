package loan.backend.repayment;

import java.util.Optional;

/** Remembers which Idempotency-Key values are running or finished (FR-RP-04). */
public interface IdempotencyStore {

    /** True if this call got the key first; false if someone else already holds it. */
    boolean claim(String key);

    /** The repayment id stored by {@link #complete}, empty while the first request is still running. */
    Optional<Long> result(String key);

    void complete(String key, long repaymentId);

    /** Frees the key after a failed attempt, so the client can retry. */
    void release(String key);
}
