package loan.backend.repayment;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class RedisIdempotencyStore implements IdempotencyStore {

    private static final Duration TTL = Duration.ofHours(24);
    private static final String PENDING = "PENDING";

    private final StringRedisTemplate redis;

    @Override
    public boolean claim(String key) {
        return Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(key, PENDING, TTL));
    }

    @Override
    public Optional<Long> result(String key) {
        String value = redis.opsForValue().get(key);
        if (value == null || PENDING.equals(value)) {
            return Optional.empty();
        }
        return Optional.of(Long.parseLong(value));
    }

    @Override
    public void complete(String key, long repaymentId) {
        redis.opsForValue().set(key, Long.toString(repaymentId), TTL);
    }

    @Override
    public void release(String key) {
        redis.delete(key);
    }
}
