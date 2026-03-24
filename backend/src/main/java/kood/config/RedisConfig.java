package kood.config;

import java.time.Duration;
import java.util.Objects;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.lang.NonNull;
import org.springframework.session.data.redis.config.annotation.web.http.EnableRedisHttpSession;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Redis Configuration for caching and session management
 */
@Configuration
@EnableCaching
@EnableRedisHttpSession(maxInactiveIntervalInSeconds = 604800) // 7 days
public class RedisConfig {

	@NonNull
	private final ObjectMapper objectMapper;

	public RedisConfig(@NonNull ObjectMapper objectMapper) {
		this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
	}

	/**
	 * Configure Redis template for cart and general data storage
	 */
	@Bean
	public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
		RedisTemplate<String, Object> template = new RedisTemplate<>();
		template.setConnectionFactory(Objects.requireNonNull(connectionFactory));

		// Use String serialization for keys
		template.setKeySerializer(new StringRedisSerializer());
		template.setHashKeySerializer(new StringRedisSerializer());

		// Use JSON serialization for values with type information
		ObjectMapper redisObjectMapper = objectMapper.copy();
		redisObjectMapper.activateDefaultTyping(
				redisObjectMapper.getPolymorphicTypeValidator(),
				ObjectMapper.DefaultTyping.NON_FINAL,
				com.fasterxml.jackson.annotation.JsonTypeInfo.As.PROPERTY);

		RedisSerializer<Object> serializer = new GenericJackson2JsonRedisSerializer(redisObjectMapper);
		template.setValueSerializer(serializer);
		template.setHashValueSerializer(serializer);

		template.afterPropertiesSet();
		return template;
	}

	/**
	 * Configure cache manager for product and category caching
	 */
	@Bean
	public RedisCacheManager cacheManager(RedisConnectionFactory connectionFactory) {
		ObjectMapper redisObjectMapper = objectMapper.copy();
		redisObjectMapper.activateDefaultTyping(
				redisObjectMapper.getPolymorphicTypeValidator(),
				ObjectMapper.DefaultTyping.NON_FINAL,
				com.fasterxml.jackson.annotation.JsonTypeInfo.As.PROPERTY);

		RedisSerializer<Object> cacheValueSerializer = new GenericJackson2JsonRedisSerializer(redisObjectMapper);

		RedisCacheConfiguration cacheConfig = RedisCacheConfiguration.defaultCacheConfig()
				.entryTtl(Objects.requireNonNull(Duration.ofHours(1), "cache TTL must not be null")) // Cache for 1 hour
				.disableCachingNullValues()
				.serializeKeysWith(
						RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
				.serializeValuesWith(RedisSerializationContext.SerializationPair
						.fromSerializer(cacheValueSerializer));

		return RedisCacheManager.builder(Objects.requireNonNull(connectionFactory))
				.cacheDefaults(cacheConfig)
				.transactionAware()
				.build();
	}
}
