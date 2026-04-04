package kood.config;

import java.time.Duration;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.JavaType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.SimpleCacheErrorHandler;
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
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;

/**
 * Redis Configuration for caching and session management
 */
@Configuration
@EnableCaching
@EnableRedisHttpSession(maxInactiveIntervalInSeconds = 604800, redisNamespace = "dot-com-retail:v2:sessions") // 7 days
public class RedisConfig {

	private static final Logger log = LoggerFactory.getLogger(RedisConfig.class);
	// Bump namespace when cache serialization changes to avoid stale entries
	private static final String CACHE_NAMESPACE = "dot-com-retail:v5:caches";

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
		RedisSerializer<Object> serializer = new GenericJackson2JsonRedisSerializer(createRedisObjectMapper());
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
		RedisSerializer<Object> cacheValueSerializer = new GenericJackson2JsonRedisSerializer(
				createRedisObjectMapper());

		RedisCacheConfiguration cacheConfig = RedisCacheConfiguration.defaultCacheConfig()
				.prefixCacheNameWith(CACHE_NAMESPACE + "::")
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

	@Bean
	public CacheErrorHandler cacheErrorHandler() {
		return new SimpleCacheErrorHandler() {
			@Override
			public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
				log.warn(
						"Cache read failed for cache='{}', key='{}'. Falling back to source and evicting stale value. Reason: {}",
						cache != null ? cache.getName() : "unknown",
						key,
						exception.getMessage());
				if (cache != null) {
					try {
						cache.evict(key);
					} catch (RuntimeException evictException) {
						log.debug("Failed to evict stale cache key '{}' from cache '{}': {}",
								key,
								cache.getName(),
								evictException.getMessage());
					}
				}
			}
		};
	}

	private ObjectMapper createRedisObjectMapper() {
		ObjectMapper redisObjectMapper = objectMapper.copy();
		BasicPolymorphicTypeValidator ptv = BasicPolymorphicTypeValidator.builder()
				.allowIfSubType("kood.")
				.allowIfSubType("java.lang.")
				.allowIfSubType("java.util.")
				.allowIfSubType("java.time.")
				.allowIfSubType("java.math.")
				.allowIfSubType("org.springframework.data.domain.")
				.build();
		ObjectMapper.DefaultTypeResolverBuilder typer = new ObjectMapper.DefaultTypeResolverBuilder(
				ObjectMapper.DefaultTyping.NON_FINAL, ptv) {
			@Override
			public boolean useForType(JavaType type) {
				return !type.isPrimitive();
			}
		};
		typer.init(JsonTypeInfo.Id.CLASS, null);
		typer.inclusion(JsonTypeInfo.As.PROPERTY);
		typer.typeProperty("@class");
		redisObjectMapper.setDefaultTyping(typer);
		return redisObjectMapper;
	}
}
