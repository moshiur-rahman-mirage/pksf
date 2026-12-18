package loan.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;

import java.time.Duration;

/**
 * Cache-aside for dashboard and report queries (FR-RPT-07): Redis, 5 minute TTL.
 * Keys look like "cache:dashboard:all" or "cache:charts:trend:3".
 * Values use Java serialization, so the cached DTOs implement Serializable.
 */
@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    CacheManager cacheManager(RedisConnectionFactory connectionFactory,
                              @Value("${app.cache.ttl-minutes:5}") long ttlMinutes) {
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(ttlMinutes))
                .disableCachingNullValues()
                .computePrefixWith(name -> "cache:" + name + ":")
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(RedisSerializer.java(getClass().getClassLoader())));
        return RedisCacheManager.builder(connectionFactory).cacheDefaults(config).build();
    }
}
