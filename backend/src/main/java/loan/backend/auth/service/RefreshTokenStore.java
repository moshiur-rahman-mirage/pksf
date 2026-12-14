package loan.backend.auth.service;


import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Service
public class RefreshTokenStore {

    private final StringRedisTemplate redisTemplate;

    private static final DefaultRedisScript<Long> ROTATE_SCRIPT =
            new DefaultRedisScript<>(
                    """
                    if redis.call('EXISTS', KEYS[1]) == 1 then
                        redis.call('DEL', KEYS[1])
                        redis.call('SET', KEYS[2], '1', 'EX', ARGV[1])
                        return 1
                    end
                    return 0
                    """,
                    Long.class
            );

    public RefreshTokenStore(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    private String key(String email, String jti) {
        return "refresh:" + email + ":" + jti;
    }

    public void save(String email, String jti, Duration ttl) {
        redisTemplate.opsForValue().set(
                key(email, jti),
                "1",
                ttl
        );
    }

    public void delete(String email, String jti) {
        redisTemplate.delete(key(email, jti));
    }

    public boolean rotate(
            String email,
            String oldJti,
            String newJti,
            Duration ttl
    ) {
        Long result = redisTemplate.execute(
                ROTATE_SCRIPT,
                List.of(
                        key(email, oldJti),
                        key(email, newJti)
                ),
                String.valueOf(ttl.toSeconds())
        );

        return Long.valueOf(1).equals(result);
    }
}
