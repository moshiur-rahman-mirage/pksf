package loan.backend.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Service
public class LoginAttemptService {
    private static final String PREFIX = "login:fail:";
    private final StringRedisTemplate redisTemplate;

    private final int maxAttempts;
    private final Duration lockDuration;

    public LoginAttemptService(StringRedisTemplate redisTemplate, @Value("${app.security.lockout.max-attempts:5}") int maxAttempts, @Value("${app.security.lockout.duration-minutes}") Duration lockDuration) {
        this.redisTemplate = redisTemplate;
        this.maxAttempts = maxAttempts;
        this.lockDuration = lockDuration;
    }

    private String key(String email) {
        return PREFIX + email.trim().toLowerCase();
    }

    public boolean isLocked(String email) {
        String value = redisTemplate.opsForValue().get(key(email));
        return value != null && Integer.parseInt(value) >= maxAttempts;
    }

    public long retryAfterSeconds(String email) {
        Long ttl = redisTemplate.getExpire(key(email), TimeUnit.SECONDS);
        return (ttl == null || ttl < 0) ? 0 : ttl;
    }

    private void recordFailures(String email){
        String key = key(email);
        Long count = redisTemplate.opsForValue().increment(key);

        if(count!=null && (count==1 || count == maxAttempts)){
            redisTemplate.expire(key,lockDuration);
        }
    }

    public void reset(String email){
        redisTemplate.delete(key(email));
    }
}
